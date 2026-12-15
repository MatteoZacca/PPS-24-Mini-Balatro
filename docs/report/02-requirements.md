# 2. Requirement Specification

## 2.1 Requisiti di Business

* L'applicazione vuole essere una replica ridotta del gioco roguelike deckbuilder *Balatro*.

* **Success Criteria:** Il progetto può essere considerato completato con successo se e solo se:
  * Un utente può giocare una `Run` completa dall'`Ante` 1 fino ad una condizione di  `Victory` o `GameOver`, salvare e riprendere lo stato su due piattaforme con runtime distinti (Desktop JVM e Browser Web), ottenendo un comportamento identico al 100% a parità di `RunSeed`.
---

## 2.2 Modello di Dominio

Il dominio applicativo è un **motore di regole combinatorio a turni per il calcolo di punteggi legati al mondo del poker con progressione roguelike ed economia di risorse**. Per evitare un modello monolitico e prevenire collisioni semantiche tra termini omonimi, il dominio è partizionato in **4 Bounded Context**:

1. **`Scoring` (Core Domain):** Classificazione della `PokerHand`, individuazione delle `ScoringCards` e valutazione deterministica ordinata da sinistra a destra della pipeline `Chips × Mult` (`PlayedCards` $\rightarrow$ `HeldCards` $\rightarrow$ `Independent Jokers`).
2. **`Encounter` (Supporting Subdomain):** Ciclo di vita del singolo `Blind`, gestione delle zone delle carte (`DrawPile`, `HeldHand`, `DiscardPile`) sotto l'invariante di conservazione delle 52 carte, controllo dei budget `HandsRemaining` e `DiscardsRemaining` e accumulo di `RoundScore` rispetto a `TargetChips`.
3. **`Economy` (Supporting Subdomain):** Gestione del `Bankroll` (`Dollars`), calcolo del `CashOut` (`BlindReward`, mani residue, interessi), generazione dell'inventario dello `Shop` (con pesi di rarità e regola anti-duplicati), acquisto e vendita di `Joker` (con limite di 5 slot) e gestione del costo crescente di `Reroll`.
4. **`Progression` (Supporting Subdomain):** Macro-ciclo della `Run` attraverso `2` `Ante` (`6` `Blind` complessivi), persistenza di `Joker` (inclusi ordine e stato cumulativo) e `Bankroll` tra `Blind` e tra `Ante`, gestione del `RunSeed` deterministico e transizioni di fase (`InEncounter` $\rightarrow$ `InShop` $\rightarrow$ `Victory` / `GameOver`; il `CashOut` è un dato mostrato in `InShop`, non una fase).

### Glossario dell'Ubiquitous Language

| Termine (`Ubiquitous Language`) | Bounded Context | Definizione |
| :--- | :--- | :--- |
| `Run` | Progression | Intera sessione di gioco dall'`Ante` 1 fino alla condizione di `Victory` o `GameOver`, governata da un `RunSeed`. |
| `RunSeed` | Progression / Shared | Valore deterministico che governa il mescolamento del `DrawPile` e l'estrazione delle offerte nello `Shop`. |
| `Ante` | Progression | Macro-livello di difficoltà (`1` o `2`), composto da `3` `Blind` sequenziali (`Small`, `Big`, `Boss`). |
| `Blind` | Progression / Encounter | Singolo turno di punteggio (`Small`, `Big` o `Boss`) definito da `TargetChips` e `BlindReward`. Il `Boss` determina la fine dell'`Ante` corrente. | 
| `DrawPile` | Encounter | Mazzo di carte non ancora pescate nel `Blind` corrente (inizializzato con le 52 carte standard mescolate). | 
| `HeldHand` | Encounter | Insieme ordinato delle carte attualmente in mano al giocatore (fino a `8` carte). |
| `DiscardPile` | Encounter | Mazzo separato contenente le carte giocate o scartate durante il `Blind` corrente. | 
| `PlayedCards` | Encounter / Scoring | Sottoinsieme ordinato da `1` a `5` carte selezionate e giocate dal giocatore in un turno. | 
| `ScoringCards` | Scoring | Sottoinsieme di `PlayedCards` che compongono effettivamente la `PokerHand` classificata (esclusi i *kicker*). | 
| `HeldCards` | Scoring | Carte rimaste in `HeldHand` nel turno corrente dopo la rimozione di `PlayedCards`. | 
| `PokerHand` | Scoring | Una delle 10 combinazioni pokeristiche standard (`HighCard` .. `RoyalFlush`), dotata di `BaseChips` e `BaseMult` fissi. | 
| `HandsRemaining` | Encounter | Numero di giocate rimanenti nel `Blind` corrente prima dellaa condizione di `GameOver` (valore iniziale: `4`). | 
| `DiscardsRemaining` | Encounter | Numeri di scarti a dispozione nel `Blind` corrente (valore iniziale: `3`). | 
| `Chips` / `+Mult` / `×Mult` | Scoring | Registri di punteggio distinti; `+Mult` (additivo) e `×Mult` (moltiplicativo) non commutano; il punteggio della giocata è $\lfloor \text{Chips} \times \text{Mult} \rfloor$. |
| `Joker` | Scoring / Economy / Progression | Carta speciale posseduta dal giocatore (massimo `5`), ordinabile liberamente, persistente tra `Blind` e `Ante`, con rarità, prezzo di acquisto, valore di vendita ed eventuale stato interno cumulativo. |
| `Bankroll` (`Dollars`) | Economy / Progression | Liquidità (non negativa) posseduta dal giocatore (valore iniziale: `$4`). |
| `Shop` | Economy | Fase accessibile a seguito del superamento di ogni `Blind` (eccetto il `Boss` dell'`Ante` 2) per acquistare `Joker`, vendere `Joker` posseduti ed effettuare `Reroll`. |
| `CashOut` | Economy | Ricompensa in `Dollars` accreditata al superamento di un `Blind` (`BlindReward` + `UnusedHandsBonus` + `InterestBonus`). |

---

## 2.3 Requisiti Funzionali

### Definition of Done (DoD) Globale
Ogni requisito funzionale (`FR-U*`, `FR-S*`) e non funzionale (`NFR-*`) si considera **Done** quando soddisfa congiuntamente tutti i seguenti criteri:
1. Tutti i **Criteri di Accettazione (AC)** specifici del requisito risultano verificati da test automatici (unitari, di integrazione o E2E) eseguibili in parallelo e in locale senza pipeline CI.
2. Il codice rispetta i confini detatti da DDD e Architettura Esagonale, supera l'analisi statica senza errori o warning, include commenti di documentazione (Scaladoc) sulle interfacce pubbliche ed è integrato tramite Pull Request revisionata con commit conforme a *Conventional Commits*.
3. Le sezioni pertinenti della relazione finale e i file di processo in `process/` risultano aggiornati.

---

### 2.3.1 Requisiti Utente (User Stories)

| ID | User Story | Acceptance Criteria (AC) | DoD |
| :--- | :--- | :--- | :--- |
| **FR-U01** | Come giocatore, voglio avviare una nuova `Run` (opzionalmente specificando un `RunSeed`), per iniziare dall'`Ante` 1 (`Small` `Blind`) con stato iniziale pulito o riproducibile. | Il sistema accetta il comando di avvio (con `RunSeed` opzionale), inizializza `Bankroll = $4`, `Ante = 1`, `Blind = Small`, `Joker = []`, e distribuisce le prime `8` carte in `HeldHand`. Due `Run` con medesimo `RunSeed` producono la medesima `HeldHand` iniziale. | Global DoD + Test determinismo `RunSeed` su JVM e JS |
| **FR-U02** | Come giocatore, voglio visualizzare in ogni turno `Ante`, `Blind`, `RoundScore / TargetChips`, `HandsRemaining`, `DiscardsRemaining`, `Bankroll`, i miei `Joker` nell'ordine corrente (con eventuale contatore accumulato) e le carte in `HeldHand` con indice posizionale, per pianificare la giocata. | Ogni stato attivo espone tutti i campi indicati; ciascuna carta mostra chiaramente rango, seme e valore base in `Chips`. | Global DoD + Test rendering view CLI e Browser |
| **FR-U03** | Come giocatore, voglio selezionare da `1` a `5` carte dalla mia `HeldHand` in un ordine preciso e confermare la giocata, per calcolare il punteggio e avvicinarmi a `TargetChips`. | Selezioni di `0` o `> 5` carte, indici duplicati o non presenti in `HeldHand` sono rifiutate con messaggio di errore chiaro senza consumare `HandsRemaining`. Una giocata valida aggiorna `RoundScore`, sposta `PlayedCards` in `DiscardPile`, pesca carte da `DrawPile` fino a `8` in `HeldHand` e decrementa `HandsRemaining` di `1`. | Global DoD + Test unitari/integrativi + E2E |
| **FR-U04** | Come giocatore, voglio visualizzare la sequenza ordinata passo-passo di calcolo della giocata (`PokerHand` rilevata, `Chips` di ogni `ScoringCard`, trigger su `HeldCards`, trigger di ogni `Joker`, totale `Chips × Mult`), per comprendere l'impatto di carte e ordine dei `Joker`. | Dopo ogni giocata valida l'interfaccia presenta la lista ordinata degli eventi di punteggio coerente con il punteggio sommato a `RoundScore`. | Global DoD + Test corrispondenza traccia/totale |
| **FR-U05** | Come giocatore, voglio selezionare da `1` a `5` carte dalla mia `HeldHand` e scartarle (fino a `3` volte per `Blind`), per pescare nuove carte dal `DrawPile`. | Con `DiscardsRemaining > 0` e selezione valida (`1..5` carte distinte in `HeldHand`), le carte passano in `DiscardPile`, vengono pescate altrettante carte da `DrawPile` (fino a esaurimento) e `DiscardsRemaining` cala di `1` (aggiornando eventuali `Joker` reattivi allo scarto). Con `DiscardsRemaining == 0`, l'azione è rifiutata con errore esplicito. | Global DoD + Test conservazione carte e budget |
| **FR-U06** | Come giocatore, voglio poter modificare l'ordine sinistro-destro dei `Joker` posseduti (sia durante un `Blind` sia nello `Shop`), per posizionare i `+Mult` prima dei `×Mult` e massimizzare il punteggio. | Forniti due indici validi nella lista dei `Joker` posseduti, le loro posizioni vengono scambiate; indici fuori range sono rifiutati. Il nuovo ordine ha effetto immediato sulla giocata successiva. | Global DoD + Test non-commutatività ordine `Joker` |
| **FR-U07** | Come giocatore, voglio visualizzare il riepilogo del `CashOut` (`BlindReward`, `UnusedHandsBonus`, `InterestBonus`, totale accreditato) quando raggiungo o supero `TargetChips`, per verificare i `Dollars` ottenuti prima dello `Shop`. | Al raggiungimento di `RoundScore >= TargetChips`, il `Blind` termina immediatamente, i `Dollars` calcolati vengono aggiunti al `Bankroll` e la `Run` transita allo `Shop` (oppure a `Victory` se si tratta del `Boss` dell'`Ante` 2). | Global DoD + Test transizione `Blind` $\rightarrow$ `CashOut` $\rightarrow$ `Shop` |
| **FR-U08** | Come giocatore, voglio visualizzare i `Joker` offerti nello `Shop` (nome, rarità, descrizione effetto, prezzo) e acquistarne uno, per potenziare la mia `Run`. | L'acquisto riesce se e solo se `Bankroll >= price`, lo slot non è già stato venduto e `ownedJokers.size < 5`; detrae `price`, accoda il `Joker` alla lista posseduta e marca lo slot come venduto. Ogni violazione restituisce errore esplicito senza alterare lo stato. | Global DoD + Test invarianti `Shop` (budget e cap 5 slot) |
| **FR-U09** | Come giocatore, voglio poter vendere un `Joker` posseduto durante la fase di `Shop` a metà del prezzo d'acquisto, per liberare uno slot o ottenere `Dollars`. | La vendita rimuove il `Joker` specificato e accredita $\max(1, \lfloor \text{buyPrice} / 2 \rfloor)$ al `Bankroll`. La vendita di un `Joker` inesistente o fuori dalla fase di `Shop` è rifiutata. | Global DoD + Test vendita e arrotondamento |
| **FR-U10** | Come giocatore, voglio rigenerare le offerte dello `Shop` pagando il costo di `Reroll`, oppure uscire dallo `Shop` per iniziare il `Blind` successivo. | Il `Reroll` riesce solo se `Bankroll >= currentRerollCost`, detrae il costo, genera nuove offerte valide e aumenta `currentRerollCost` di `+$1` per lo `Shop` corrente. Uscendo dallo `Shop`, inizia il `Blind` successivo con `DrawPile` ripristinato a 52 carte e `Joker`/`Bankroll` preservati. | Global DoD + Test escalation `Reroll` e persistenza intra-`Blind`/intra-`Ante` |
| **FR-U11** | Come giocatore, voglio ricevere un esito esplicito di `Victory` al superamento del `Boss` `Blind` dell'`Ante` 2, oppure di `GameOver` se esaurisco `HandsRemaining` con `RoundScore < TargetChips`, potendo avviare una nuova `Run`. | In stato `Victory` o `GameOver` nessuna azione di gioco o `Shop` è accettata; il sistema visualizza il riepilogo finale (`Ante` raggiunto, punteggio finale, `RunSeed`). | Global DoD + Test stati terminali |
| **FR-U12** | Come giocatore, voglio salvare la `Run` corrente (su file JSON locale su JVM o su `localStorage` nel Browser) e riprenderla alla riapertura dell'applicazione. | Alla riapertura dell'app o al refresh della pagina browser, la `Run` salvata viene ripristinata integralmente (`Ante`, `Blind`, `Bankroll`, `Joker` con ordine e stato cumulativo, zone del `Blind` attivo). Un salvataggio corrotto o manipolato viene rifiutato con errore controllato senza crash. | Global DoD + Test persistenza JVM (temp dir) e JS (`JSDOM`/Playwright) |

---

### 2.3.2 Requisiti di Sistema

#### A. Progressione `Ante` e `Blind` (`FR-S01`)
* La `Run` è composta esattamente da **2 `Ante`**, ciascuno articolato in **3 `Blind`** sequenziali (`Small` $\rightarrow$ `Big` $\rightarrow$ `Boss`), per un totale di **6 `Blind`**. Non è previsto lo *skip* dei `Blind`.
* `Small`, `Big` e `Boss` non applicano modificatori speciali o debuff alle carte; essi differiscono esclusivamente per `TargetChips`, `BlindReward` (secondo lo schema classico di Balatro):

| `Ante` | `Blind` | `TargetChips` | `BlindReward` | Avanzamento in caso di superamento |
| :---: | :--- | :---: | :---: | :--- |
| 1 | `Small` | 300 | $3 | `CashOut` $\rightarrow$ `Shop` $\rightarrow$ `Ante 1 Big` |
| 1 | `Big` | 450 | $4 | `CashOut` $\rightarrow$ `Shop` $\rightarrow$ `Ante 1 Boss` |
| 1 | `Boss` | 600 | $5 | `CashOut` $\rightarrow$ `Shop` $\rightarrow$ `Ante 2 Small` |
| 2 | `Small` | 800 | $3 | `CashOut` $\rightarrow$ `Shop` $\rightarrow$ `Ante 2 Big` |
| 2 | `Big` | 1.200 | $4 | `CashOut` $\rightarrow$ `Shop` $\rightarrow$ `Ante 2 Boss` |
| 2 | `Boss` | 1.600 | $5 | `Victory` (fine `Run`) |

#### B. Mazzo da 52 Carte, Zone e Invariante di Conservazione (`FR-S02`)
* All'inizio di ogni `Blind`, il `DrawPile` è inizializzato con il mazzo standard da **52 carte** (`4` semi: `Spades`, `Hearts`, `Clubs`, `Diamonds` $\times$ `13` semi con ordine crescente `2 < 3 < 4 < 5 < 6 < 7 < 8 < 9 < 10 < J < Q < K < A`), mescolato deterministicamente tramite il `RunSeed` corrente.
* Valore base in `Chips` di ciascuna carta:
  * `2..10`: valore dichiarato (`+2`..`+10` `Chips`)
  * `J`, `Q`, `K`: `+10` `Chips`
  * `A`: `+11` `Chips`
* **Stato iniziale di ogni `Blind`:** `HandsRemaining = 4`, `DiscardsRemaining = 3`, `RoundScore = 0`, `DiscardPile = []`. Vengono pescate le prime `8` carte dalla cima di `DrawPile` in `HeldHand`.
* In ogni istante di un `Blind` attivo, `DrawPile`, `HeldHand` e `DiscardPile` sono **a due a due disgiunti** e la loro unione contiene esattamente tutte le `52` istanze di carta del mazzo.
* Dopo ogni giocata o scarto di $k \in \{1..5\}$ carte, le $k$ carte rimosse da `HeldHand` vengono aggiunte a `DiscardPile` e vengono pescate $\min(k, |\text{DrawPile}|)$ carte dalla cima di `DrawPile` verso `HeldHand`. Se `DrawPile` si esaurisce durante il `Blind`, `DiscardPile` **non** viene rimescolato fino al `Blind` successivo.

#### C. Classificazione delle 10 `PokerHand` (`FR-S03`)
* Date da `1` a `5` `PlayedCards`, il sistema riconosce la **migliore** `PokerHand` secondo  priorità decrescente e isola l'esatto sottoinsieme `ScoringCards` (i *kicker* non partecipano allo scoring):

| Priorità | `PokerHand` | `BaseChips` | `BaseMult` | `ScoringCards` incluse |
| :---: | :--- | :---: | :---: | :--- |
| 1 | `RoyalFlush` (`10-J-Q-K-A` stesso seme) | 100 | 8 | Tutte e 5 le carte |
| 2 | `StraightFlush` (5 semi consecutivi stesso seme; `A-2-3-4-5` valida) | 100 | 8 | Tutte e 5 le carte |
| 3 | `FourOfAKind` (4 carte dello stesso rango) | 60 | 7 | Solo le 4 carte del poker |
| 4 | `FullHouse` (Tris + Coppia) | 40 | 4 | Tutte e 5 le carte |
| 5 | `Flush` (5 carte dello stesso seme) | 35 | 4 | Tutte e 5 le carte |
| 6 | `Straight` (5 semi consecutivi; `A-2-3-4-5` valida; no wrap-around `Q-K-A-2-3`) | 30 | 4 | Tutte e 5 le carte |
| 7 | `ThreeOfAKind` (3 carte dello stesso rango) | 30 | 3 | Solo le 3 carte del tris |
| 8 | `TwoPair` (2 coppie di semi distinti) | 20 | 2 | Solo le 4 carte delle due coppie |
| 9 | `Pair` (2 carte dello stesso rango) | 10 | 2 | Solo le 2 carte della coppia |
| 10 | `HighCard` (nessuna combinazione superiore) | 5 | 1 | Solo la carta di rango ordinale più alto |

#### D. Pipeline Deterministica `Chips × Mult` (`FR-S04`)
La valutazione di una giocata esegue le seguenti 4 fasi **rigorosamente in ordine da sinistra a destra**:
1. **Fase 0 — Base `PokerHand`:** Inizializza `(Chips, Mult)` con `(BaseChips, BaseMult)` della `PokerHand` classificata. Aggiorna eventuali `Joker` con scaling attivato dall'azione di gioco (es. `Green Joker`: `accumulatedMult += 1`).
2. **Fase 1 — `PlayedCards` (`ScoringCards` da sinistra a destra):** Per ciascuna carta $c \in \text{ScoringCards}$ nell'ordine di selezione del giocatore:
   * Aggiunge i `Chips` base del rango di $c$ a `Chips`.
   * Attiva tutti i `Joker` posseduti con fase `OnCardScored` (nell'ordine da sinistra a destra dei `Joker`) il cui predicato è soddisfatto da $c$.
3. **Fase 2 — `HeldCards` (da sinistra a destra):** Per ciascuna carta $h \in \text{HeldCards}$ rimasta in `HeldHand`:
   * Attiva tutti i `Joker` posseduti con fase `OnCardHeldInHand` (nell'ordine sinistro-destro dei `Joker`) il cui predicato è soddisfatto da $h$.
4. **Fase 3 — `Independent Jokers` (da sinistra a destra):** Per ciascun `Joker` posseduto con fase `Independent`, nell'esatto ordine posizionale impostato dal giocatore, applica `+Chips`, `+Mult` o `×Mult` (rispettando rigorosamente la non-commutatività: $(m + a) \times b \neq (m \times b) + a$).
5. **Risoluzione finale:** Il punteggio della giocata è $\lfloor \text{Chips}_{\text{final}} \times \text{Mult}_{\text{final}} \rfloor$ (con `Chips` $\ge 0$ e `Mult` $\ge 0$), sommato a `RoundScore`.

#### E. Catalogo Deterministico dei `Joker` e Persistenza (`FR-S05`)
Il sistema include un catalogo fisso di **12 `Joker`** distribuiti su tutte e tre le rarità (`8 Common`, `2 Uncommon`, `2 Rare`) e su tutte e tre le fasi di trigger (`OnCardScored`, `OnCardHeldInHand`, `Independent`), inclusi `+Chips`, `+Mult`, `×Mult` e stato cumulativo:

| ID | Nome `Joker` | Rarità | Prezzo | Vendita | Fase di Trigger | Regola Esatta |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- |
| `j_joker` | Joker | `Common` | $2 | $1 | `Independent` | `+4 Mult`. |
| `j_jolly` | Jolly Joker | `Common` | $3 | $1 | `Independent` | `+8 Mult` se `PokerHand` $\in$ {`Pair`, `TwoPair`, `ThreeOfAKind`, `FullHouse`, `FourOfAKind`}. |
| `j_half` | Half Joker | `Common` | $5 | $2 | `Independent` | `+20 Mult` se $|\text{PlayedCards}| \le 3$. |
| `j_banner` | Banner | `Common` | $5 | $2 | `Independent` | `+30 Chips` per ciascun `DiscardsRemaining` al momento della giocata. |
| `j_lusty` | Lusty Joker | `Common` | $5 | $2 | `OnCardScored` | `+3 Mult` per ogni carta di seme `Hearts` in `ScoringCards`. |
| `j_fibonacci` | Fibonacci | `Uncommon` | $8 | $4 | `OnCardScored` | `+8 Mult` per ogni carta di rango `A`, `2`, `3`, `5` o `8` in `ScoringCards`. |
| `j_shoot_moon` | Shoot the Moon | `Common` | $5 | $2 | `OnCardHeldInHand` | `+13 Mult` per ogni `Queen` presente in `HeldCards`. |
| `j_raised_fist` | Raised Fist | `Common` | $5 | $2 | `OnCardHeldInHand` | Individua la carta più a destra in `HeldCards` di rango ordinale minimo e aggiunge `+(2 × baseChips)` al `Mult` (nessun effetto se `HeldCards` è vuoto). |
| `j_green` | Green Joker | `Common` | $4 | $2 | `Independent` *(Stateful)* | Mantiene `accumulatedMult >= 0` (iniziale `0`): `+1` a ogni giocata (prima della Fase 3), `-1` a ogni scarto (minimo `0`); aggiunge `+accumulatedMult` al `Mult`. |
| `j_baron` | Baron | `Rare` | $8 | $4 | `OnCardHeldInHand` | `×1.5 Mult` per ogni `King` presente in `HeldCards`. |
| `j_duo` | The Duo | `Rare` | $8 | $4 | `Independent` | `×2 Mult` se `PokerHand` $\in$ {`Pair`, `TwoPair`, `ThreeOfAKind`, `FullHouse`, `FourOfAKind`}. |
| `j_acrobat` | Acrobat | `Uncommon` | $6 | $3 | `Independent` | `×3 Mult` se la giocata è l'ultima mano del `Blind` (`HandsRemaining == 1` prima del decremento). |

* I `Joker` posseduti, il loro ordine sinistro-destro, lo stato cumulativo di `Green Joker` e il `Bankroll` **persistono integralmente** intra-`Blind` e intra-`Ante` per l'intera `Run`.

#### F. Economia, `CashOut` e Regole dello `Shop` (`FR-S06`)
* **Denaro iniziale:** La `Run` inizia con `Bankroll = $4`. Il `Bankroll` non può mai diventare negativo (`>= $0`).
* **Formula di `CashOut`** al superamento di un `Blind`:
  $$\text{CashOut} = \text{BlindReward} + \text{HandsRemaining} + \min\left(5,\; \left\lfloor \frac{\text{Bankroll}}{5} \right\rfloor\right)$$
  dove `BlindReward` vale `$3` (`Small`), `$4` (`Big`) o `$5` (`Boss`), e `Bankroll` è il denaro posseduto immediatamente prima del `CashOut`.
* Ogni accesso allo `Shop` propone **2 slot `Joker`** estratti deterministicamente dal catalogo con pesi di rarità `Common 70%`, `Uncommon 25%`, `Rare 5%` (con fallback al pool residuo idoneo se la rarità estratta non ha candidati disponibili).
* Lo `Shop` non può mai proporre un `Joker` già posseduto dal giocatore né due copie dello stesso `Joker` nella medesima schermata.
* Il giocatore può possedere al massimo **5 `Joker`** contemporaneamente.
* Ogni `Joker` posseduto è vendibile nello `Shop` al prezzo $\max(1, \lfloor \text{buyPrice} / 2 \rfloor)$ `Dollars`.
* **`Reroll`:** Il primo `Reroll` di uno `Shop` costa `$5`; ogni `Reroll` successivo nel medesimo `Shop` incrementa il costo di `+$1` (`$6`, `$7`, ...). All'apertura dello `Shop` del `Blind` successivo il costo torna a `$5`.

#### G. Determinismo e Integrità della Persistenza (`FR-S07`)
* Nessuna regola di dominio dipende da generatori casuali globali: l'evoluzione casuale (mescolamento del `DrawPile`, generazione dello `Shop`) è deterministica a partire dal `RunSeed`.
* Ogni caricamento di stato salvato verifica la versione dello schema dati e ri-valida integralmente gli invarianti di dominio (conservazione delle 52 carte, `Bankroll >= 0`, `Ante in 1..2`, `ownedJokers.size <= 5`, `accumulatedMult >= 0`), rifiutando salvataggi corrotti senza compromettere l'eventuale stato corrente.

---

## 2.4 Requisiti Non Funzionali

| ID | Categoria | Requisito | DoD |
| :--- | :--- | :--- | :--- |
| **NFR-01** | **Riproducibilità** | A parità di `RunSeed` e sequenza di comandi utente, punteggi, estrazioni dello `Shop` ed esito della `Run` devono coincidere al 100% su runtime JVM e su runtime Browser JS. | Test cross-platform a parità di `RunSeed` verdi in CI |
| **NFR-02** | **Integrità** | Il sistema non deve mai ammettere stati illegali (`Bankroll < 0`, `> 5` `Joker`, duplicazione o perdita di carte tra `DrawPile`/`HeldHand`/`DiscardPile`, azioni dopo `Victory`/`GameOver`). Le scritture su file devono essere atomiche per prevenire corruzione in caso di chiusura improvvisa. | Property-based tests + test scrittura atomica e recovery |
| **NFR-03** | **Prestazioni** | La valutazione completa di una giocata (classificazione `PokerHand` + pipeline `Chips × Mult` + transizione stato) deve concludersi in `< 50 ms` su hardware standard su entrambe le piattaforme. | Suite automatica priva di regressioni/timeout |
| **NFR-04** | **Portabilità** | L'eseguibile JVM deve funzionare out-of-the-box su Linux (e preferibilmente Windows/macOS) da singolo artefatto senza file esterni obbligatori. La versione Browser deve funzionare sui principali browser moderni senza server backend. | Verifica in container Linux pulito + Browser E2E |
| **NFR-05** | **Usabilità Minimale** | Sia l'interfaccia CLI/Desktop JVM sia la pagina Browser minimale devono fornire messaggi di errore chiari su input invalidi, visibilità immediata di azioni e indici delle carte, e traccia leggibile del punteggio. | Validazione del membro "committente" + test E2E |
| **NFR-06** | **Manutenibilità e Coerenza Multi-Piattaforma** | Le entità core di dominio condivise tra le piattaforme devono minimizzare la duplicazione di codice garantendo coerenza progettuale, mentre il codice specifico di ciascuna piattaforma deve essere chiaramente partizionato. | Audit partizionamento moduli + zero duplicazione dominio |
| **NFR-07** | **Testabilità e Parallelismo** | Tutte le suite di test (unit, integration, E2E) devono supportare l'esecuzione parallela senza conflitti ed essere eseguibili in locale anche in assenza delle pipeline CI/CD. | Esecuzione parallela abilitata + guida locale in `README.md` |

---

## 2.5 Requisiti di Implementazione

* **IR-01:** Il progetto deve essere sviluppato prevalentemente in **Scala 3**.
* **IR-02:** Il sistema deve indirizzare almeno **2 piattaforme target con runtime distinti** (runtime JVM e runtime JavaScript/Browser).
* **IR-03:** Il progetto deve applicare **Domain-Driven Design** (identificazione di *Domain* e *Bounded Context*, *Entity*, *Value Object*, *Aggregate Root*, *Factory*, *Repository*, *Service* e Model Integrity Patters motivati) e riflettere l'**Hexagonal Architecture**.
* **IR-04:** Le *Releases* devono includere il PDF della relazione (compilata in CI da file Markdown) e i Fat JAR eseguibili stand-alone, oltre agli artefatti per le piattaforme target.
* **IR-05:** Adozione di Git *Conventional Commits*, rilascio di **versioni multiple** con **numeri di versione calcolati automaticamente**.
* **IR-06:** Dipendenze dichiarate formalmente (con locking ove ragionevole) e aggiornate automaticamente, analisi statica automatizzata, test automatici unitari, di integrazione ed end-to-end (con containerizzazione ove applicabile) e procedura automatica di calcolo e commento della test coverage.
* **IR-07:** Pipeline CI/CD complete con **matrici di build/test**, esecuzione dell'intera suite di test in CI, rilascio automatico degli artefatti sui repository target e configurazione sicura per eventuali Pull Request da fork esterni.
* **IR-08:** Processo iterativo *SCRUM-inspired* con ruoli definiti, tracciamento di product backlog, sprint backlog e brevi report di inizio/fine sprint in file testuali versionati nella cartella `process/`.
