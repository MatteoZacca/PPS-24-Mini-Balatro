# 3. Architectural Design

Questo capitolo documenta l'architettura complessiva di **Mini-Balatro**, i confini di dominio secondo il **Domain-Driven Design (DDD)**, i pattern di integrazione della **Context Map**, l'organizzazione secondo l'**Architettura Esagonale** (*Ports & Adapters* / *Concentric Layering*) e le scelte macro-tecnologiche. Le firme esatte dei tipi sono in `modules/core/shared/src/main/scala/minibalatro/` e le regole di dipendenza descritte qui sono verificate automaticamente in CI da `ArchitectureTest`.

---

## 3.1 Bounded Context e Scomposizione del Dominio

Il dominio applicativo è un motore di regole deterministico a turni per il calcolo di punteggi pokeristici con progressione roguelike ed economia di risorse. Invece di un modello monolitico, il dominio è suddiviso in **4 Bounded Context** più un **Shared Kernel** minimale (`minibalatro.shared`):

| Contesto | Classificazione DDD | Package | Responsabilità esclusiva |
| :--- | :--- | :--- | :--- |
| **`Scoring`** | **Core Domain** | `minibalatro.scoring` | Classificazione delle 10 `PokerHand`, isolamento delle `ScoringCards`, DSL interno Scala 3 per i 12 `Joker`, pipeline deterministica `Chips` $\times$ `Mult` e produzione della traccia (`Step`). Stateless: non conosce mazzo, denaro, Ante o fasi. |
| **`Encounter`** | Supporting Subdomain | `minibalatro.encounter` | Ciclo di vita del singolo `Blind`: conservazione delle 52 carte nelle 3 zone disgiunte (`drawPile`, `heldHand`, `discardPile`), validazione selezioni (`1..5` indici unici), budget (`handsRemaining`, `discardsRemaining`) e confronto `roundScore` vs `targetChips`. |
| **`Economy`** | Supporting Subdomain | `minibalatro.economy` | Calcolo del `CashOut`, apertura e gestione dello `Shop` a 2 slot, acquisto con limite di 5 `Joker`, `Reroll` con costo crescente e calcolo del valore di vendita. Parametrico sul tipo di oggetto venduto (`Shop[J]`, `ShopItem[J]`): non conosce le regole dei `Joker`. |
| **`Progression`** | Supporting Subdomain | `minibalatro.progression` | Macro-ciclo della `Run` (8 `Ante` $\times$ 3 `Blind`), tabella esaustiva `Phase` $\times$ `Move`, calcolo di `targetChips`, `Catalog` unico dei 12 `Joker`, coordinamento tra i contesti, ingresso unico (`Game`) e persistenza validata (`SaveJson`, `RunRepository`). |
| **`Shared Kernel`** | Vocabolario condiviso | `minibalatro.shared` | Soli tipi stabili usati da almeno due contesti, senza regole di business: `Suit`, `Rank`, `Card`, `BlindType`, `JokerId`, `Dollars` e `RngState`. |

### Motivazione della scomposizione (collisioni semantiche)

Un unico modello monolitico fonderebbe concetti che cambiano per ragioni diverse e hanno significati distinti nei vari contesti:

- **`Joker`:** in `Scoring` è un insieme di regole tipate (`Rule`) con eventuale `counter` interno; in `Economy` è una merce opaca `J` dentro `ShopItem[J]` dotata di prezzo e descrizione; in `Progression` è una voce del `Catalog` associata a uno slot ordinato della `Run`.
- **`Card`:** in `Scoring` è un valore da classificare e tradurre in `Chips`; in `Encounter` è un elemento univoco soggetto all'invariante di conservazione delle 52 carte tra le 3 zone.
- **`Hand`:** in `Scoring` significa combinazione pokeristica (`PokerHand`); in `Encounter` significa carte tenute in mano dal giocatore (`heldHand`, fino a 8 carte).

`PokerHand` risiede in `scoring.domain` e non nel Shared Kernel perché solo `Scoring` la classifica e la usa.

---

## 3.2 Context Map e Model Integrity Patterns

Le dipendenze tra contesti formano un grafo aciclico diretto verso il basso:

```text
           +-----------------------------------------+
           |  Outer Adapters (CLI / Browser / Save)  |
           +-------------------+---------------------+
                               |  [ACL: Command.parse / SaveJson + isValid]
                               v
           +-----------------------------------------+
           |         Progression (Downstream)        |
           +-------+--------------------+------------+
                   |                    |
        [U/D: CS]  |                    |  [U/D: CS]
                   v                    v
      +---------------------+    +--------------------+
      | Encounter (U -> D)  |    |   Economy (U)      |
      +----------+----------+    +--------------------+
                 |
      [U/D: CS]  |   (Progression importa anche Jokers/Step da Scoring [CS])
                 v
      +---------------------+
      |  Scoring [Core] (U) |
      +----------+----------+
                 |
                 +------>  [Shared Kernel: minibalatro.shared]  <------ (tutti i contesti)

Legenda: U = Upstream, D = Downstream, CS = Customer-Supplier, ACL = Anti-Corruption Layer.
Relazioni vietate (Separate Ways): Encounter <-> Economy, Scoring <-> Economy.
```

### Scelta e motivazione dei Model Integrity Patterns

Il progetto applica tre dei quattro pattern di integrità del modello del corso SPE, motivando esplicitamente l'esclusione del quarto:

| Pattern | Dove è applicato | Relazione (U $\rightarrow$ D) | Motivazione |
| :--- | :--- | :--- | :--- |
| **Shared Kernel** | `minibalatro.shared` (`Suit`, `Rank`, `Card`, `BlindType`, `JokerId`, `Dollars`, `RngState`) | Condiviso tra tutti e 4 i contesti | Mantiene un vocabolario minimo e stabile senza duplicare tipi elementari. Nessuna regola di gioco (punteggi, prezzi, obiettivi) entra nel kernel; le modifiche richiedono accordo dell'intero team. |
| **Customer-Supplier** | `Scoring` $\rightarrow$ `Encounter`<br>`Scoring` $\rightarrow$ `Progression`<br>`Encounter` $\rightarrow$ `Progression`<br>`Economy` $\rightarrow$ `Progression` | Upstream (fornitore) $\rightarrow$ Downstream (cliente) | I contesti sono sviluppati dallo stesso team di tre persone con comunicazione diretta e fiducia reciproca. Il downstream concorda contratti stabili con l'upstream (es. `ScoringInput` include `discardsRemaining` su richiesta di `Banner`; `Encounter.play` restituisce `Outcome` e `ScoringResult` senza imporre a `Encounter` di conoscere `Progression`). |
| **Anti-Corruption Layer (ACL)** | `SaveJson.read` + `Run.isValid` / `Encounter.isValid`, `Command.parse`, `FileRunRepository` / `StorageRunRepository` | Input esterno non fidato $\rightarrow$ `Progression` (dominio) | Protegge gli invarianti di dominio da dati esterni corrotti, manipolati o da eccezioni di piattaforma (file JSON manomessi, stringhe CLI malformate, permessi negati su disco o `localStorage`). Nessun tipo esterno o di libreria di serializzazione (`uPickle`) entra nel dominio. |
| **Conformist** *(non usato)* | N/A | N/A | Scartato perché non esistono team upstream esterni e non collaborativi da subire passivamente; le librerie esterne (`uPickle`, `Laminar`) sono confinate nell'anello `presentation` o negli adapter esterni. |

### Isolamento esplicito tra contesti indipendenti

- **`Encounter` e `Economy` non hanno alcuna dipendenza reciproca:** un `Blind` non conosce il concetto di denaro o `Shop`. Al termine di un `Blind`, `Encounter.play` restituisce `Outcome.BlindCleared(roundScore, handsRemaining)` e `Progression` passa quei valori a `Economy`.
- **`Scoring` ed `Economy` non hanno alcuna dipendenza reciproca:** le regole dei `Joker` e i loro prezzi evolvono per motivi indipendenti. `Shop[J]` e `ShopItem[J]` sono parametrici nel tipo `J`, rendendo impossibile a `Economy` ispezionare le regole di un `Joker`. I due aspetti si incontrano in un solo punto: `Catalog` in `progression.domain`.

### Verifica automatica della Context Map (`ArchitectureTest`)

La Context Map non è solo documentale: `modules/core/jvm/src/test/scala/minibalatro/ArchitectureTest.scala` esegue l'analisi statica dei riferimenti su tutti i sorgenti di `modules/core/shared/` ad ogni `sbt test` (locale e CI), verificando esattamente la mappa consentita:

```scala
val allowed: Map[String, Set[String]] = Map(
  "shared"      -> Set.empty,
  "scoring"     -> Set("shared"),
  "encounter"   -> Set("shared", "scoring"),
  "economy"     -> Set("shared"),
  "progression" -> Set("shared", "scoring", "encounter", "economy")
)
```

---

## 3.3 Modello Tattico DDD e Scelta dell'Unico Aggregato

Ogni mattone tattico richiesto da DDD ha una corrispondenza diretta nei tipi di `core/shared`:

| Mattone DDD | Tipi nel codice | Note di progettazione |
| :--- | :--- | :--- |
| **Aggregate Root** | `Run` (`progression.domain`) | Unico confine di consistenza transazionale e di persistenza dell'intera partita. |
| **Entity** | `Joker` posseduto (`scoring.domain`) | Identificato dal codice stabile `JokerId` (es. `"j_green"`), distinto dal nome visibile; mantiene lo stato cumulativo `counter`. |
| **Value Object** | `Card`, `Dollars`, `RngState`, `CashOut`, `Rule`, `Amount`, `Effect`, `Step`, `ScoringInput`, `ScoringResult`, `ShopItem[J]` | Immutabili, definiti per valore; `Dollars` (opaque type) rende impossibile costruire importi negativi; `RngState` (opaque type, SplitMix64) rende la casualità un valore puro. |
| **Factory** | `Run.start`, `Encounter.start`, `Shop.open`, `SaveJson.read` (reconstitution factory) | Garantiscono la creazione di stati iniziali o ricostituiti sempre validi rispetto agli invarianti di dominio. |
| **Repository** | `RunRepository` (`progression.application`) | Porta astratta di persistenza per l'aggregato `Run` (`load` / `save`), implementata dagli adapter di piattaforma. |
| **Domain Service** | `Scoring` (`scoring.domain`) | Operazioni stateless che non appartengono a una singola entità (`classify`, `play`, `discard`). |
| **Application Service** | `Game` (`progression.application`) | Punto di ingresso unico per gli adapter (`open`, `act`): orchestra dominio e persistenza in modo atomico. |

### Perché un solo Aggregato (`Run`) invece di più Aggregati con Event Bus

`Encounter` e `Shop` vivono dentro l'ADT `Phase` di `Run` (`Phase.InEncounter(encounter)`, `Phase.InShop(shop, cashOut)`, `Phase.Victory(score, cashOut)`, `Phase.GameOver(score)`):

1. **Stati illegali irrappresentabili a compile-time:** non è possibile trovarsi in `InShop` con un `Encounter` ancora attivo, né giocare carte su un `Blind` già terminato (quando un `Blind` termina, `Encounter.play` restituisce `BlindCleared` o `BlindFailed`, non un `Encounter`).
2. **Consistenza atomica immediata e salvataggio unico:** il passaggio `Blind` $\rightarrow$ `CashOut` $\rightarrow$ `Shop` (e l'acquisto di un `Joker` che aggiorna insieme `bankroll`, `jokers` e `shop`) avviene in una sola transizione pura (`Run.handle(move): Either[MoveError, Run]`) e si persiste con una singola scrittura su `RunRepository`.
3. **Coordinamento tramite valori di ritorno:** in un gioco single-player deterministico e sincrono non occorre un event bus asincrono. I fatti di dominio (`Outcome.BlindCleared`, `JokerBought`) sono valori restituiti dalle funzioni dei contesti upstream e gestiti immediatamente da `Run`.

---

## 3.4 Architettura Esagonale e Concentric Layering

Ogni file sorgente del progetto si colloca lungo tre coordinate ortogonali: **modulo** (`core`, `jvm-app`, `js-app`), **contesto** (`shared`, `scoring`, `encounter`, `economy`, `progression`) e **anello** (`domain`, `application`, `presentation`).

```text
+-----------------------------------------------------------------------+
|  Outer Adapters (jvm-app / js-app)                                    |
|  - Driving (UI): CLI terminale, pagina Browser (Laminar)              |
|  - Driven (Storage): FileRunRepository (atomico), StorageRunRepository|
+-----------------------------------+-----------------------------------+
                                    |  dipendenze solo verso l'interno
                                    v
+-----------------------------------------------------------------------+
|  Presentation Ring (core/*/presentation)                              |
|  - Codec JSON (uPickle): ScoringJson, EncounterJson, EconomyJson,     |
|    SaveJson                                                           |
|  - Viste e parser puri: ScoringView, EconomyView, RunView, Command    |
+-----------------------------------+-----------------------------------+
                                    |
                                    v
+-----------------------------------------------------------------------+
|  Application Ring (core/progression/application)                      |
|  - Primary entry point: Game.open, Game.act                           |
|  - Secondary port: RunRepository                                      |
+-----------------------------------+-----------------------------------+
                                    |
                                    v
+-----------------------------------------------------------------------+
|  Domain Ring (core/*/domain + core/shared)                            |
|  - Puro, immutabile, deterministico, zero I/O, zero JSON, zero UI     |
+-----------------------------------------------------------------------+
```

### Legge delle Dipendenze e motivazione rispetto a MVC

- **Legge delle dipendenze:** gli anelli esterni dipendono da quelli interni (`presentation` $\rightarrow$ `application` $\rightarrow$ `domain`), mai viceversa. Solo `presentation` può importare `uPickle`. Anche questa regola è verificata automaticamente da `ArchitectureTest`.
- **Perché Esagonale invece di MVC a 3 livelli:** in un MVC classico il database resta spesso accoppiato al modello o al controller. Nell'Architettura Esagonale sia le interfacce utente (CLI, Browser) sia i supporti di persistenza (file JSON atomico su disco, `localStorage` del browser, repository in memoria per i test) sono **adapter esterni intercambiabili** dietro porte astratte. Il nucleo puro funziona identico su entrambe le piattaforme ed è interamente testabile senza I/O o DOM.
- **Espulsione dei side effect (garanzia di `NFR-01`):** casualità (`RngState`), lettura dell'orologio per il seed predefinito, I/O su disco, `localStorage` e input/output utente risiedono solo negli adapter o passano esplicitamente come valori. In `Game.act(run, move)`, se `run.handle(move)` fallisce non viene salvato nulla; se `repo.save(next)` fallisce (`SaveFailed`), la `Run` precedente resta invariata, evitando discrepanze tra schermo e salvataggio.

---

## 3.5 Topologia dei Moduli e Strategia Multi-Piattaforma

La build attuale (`build.sbt`, Scala `3.10.1`, `sbt-scalajs-crossproject`) è organizzata in tre partizioni fisiche:

1. **`modules/core` (`crossProject(JVMPlatform, JSPlatform)`):** contiene i 4 Bounded Context e lo `Shared Kernel`, cross-compilati senza alcuna duplicazione su JVM e Scala.js.
2. **`modules/jvm-app`:** dipende da `core.jvm`; fornisce l'adapter terminale e `FileRunRepository` (scrittura su file temporaneo + `ATOMIC_MOVE`), assemblati in un singolo Fat JAR offline tramite `sbt-assembly` (`mini-balatro-<version>.jar`).
3. **`modules/js-app`:** dipende da `core.js`; fornisce l'adapter web reattivo (`Laminar`) e `StorageRunRepository` (`window.localStorage`), compilati in un bundle statico senza backend tramite `fullLinkJS`.

### Indipendenza del nucleo rispetto agli adapter di piattaforma

Poiché ogni comunicazione dall'esterno attraversa esclusivamente la porta applicativa (`Game.open`, `Game.act`) e l'ADT `Move`, il nucleo di dominio (`domain` + `application`) è disaccoppiato dalla tecnologia della seconda piattaforma. Qualunque cambio di front-end o protocollo di trasporto (inclusa un'eventuale interfaccia nativa separata, ad esempio in Go via gRPC con contratto `.proto` versionato come *Published Language* / ACL) richiede solo l'aggiunta di un nuovo adapter esterno, senza alterare né i Bounded Context né gli invarianti di dominio.
