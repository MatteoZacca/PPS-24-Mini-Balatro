# Product Backlog — Mini-Balatro

Questo file traccia i requisiti funzionali, non funzionali e di processo del progetto Mini-Balatro (corsi PPS e SPE, consegna prevista **18 gennaio 2027**).

## Suddivisione del lavoro (3 parti)

| Parte | Contesti e moduli | Owner |
| --- | --- | --- |
| **Parte 1** | `scoring/` (mani di poker, pipeline Chips × Mult, regole Joker, traccia) | TBD |
| **Parte 2** | `encounter/`, `economy/`, `js-app` (Blind, cash-out, shop, pagina browser, `localStorage`) | TBD |
| **Parte 3** | `progression/`, `jvm-app` (`Run`, fasi/mosse, catalogo, ingresso `Game`, salvataggio JSON, terminale) | TBD |
| **Condiviso** | `shared/` (vocabolario comune e `RngState`), build, CI/CD, relazione, `process/` | Tutti e tre |

## Decisioni di design che precisano la Requirement Specification v1

- **8 Ante (24 Blind)** secondo la curva Balatro (basi 300..50000, moltiplicatori ×1 / ×1,5 / ×2), non 2 Ante fissi.
- **Nessuna rarità nello Shop:** estrazione uniforme tra i Joker non posseduti e non già presenti nell'altro slot.
- **Quattro fasi della Run:** `InEncounter`, `InShop`, `Victory`, `GameOver` (nessuna fase separata `CashOut`).
- **Joker come DSL interno in Scala 3:** liste di regole espresse con un DSL interno in `scoring/` (`Amount` + `Effect`), coprendo tutti e 12 i Joker inclusi `Banner`, `Raised Fist` e `Green Joker`.

## Definition of Done (DoD) globale

Un requisito è **Done** quando:
1. Tutti i criteri di accettazione sono coperti da test automatici eseguibili in parallelo in locale (`sbt test`).
2. Il codice rispetta i confini DDD/Esagonali (`ArchitectureTest`), supera `sbt fmtCheck lint dependencyLockCheck`, documenta le interfacce pubbliche (Scaladoc) ed è integrato su `develop` tramite PR approvata con *Conventional Commits*.
3. I file di processo in `process/` e le sezioni pertinenti della relazione in `docs/report/` sono aggiornati.

## Requisiti utente (FR-U)

| ID | Sintesi | Parte | Sprint target | Stato |
| --- | --- | --- | --- | --- |
| **FR-U01** | Avvio nuova `Run` (con `RunSeed` opzionale) in Ante 1 Small Blind, `$4`, 8 carte | 3 + 2 | Sprint 2 | Todo |
| **FR-U02** | Visualizzazione stato turno (Ante, Blind, punteggio/obiettivo, budget, denaro, Joker, mano con indici) | 3 + 1 + 2 | Sprint 2 / 3 | Todo |
| **FR-U03** | Selezione 1..5 carte e giocata valida con rifiuto selezioni invalide e refill mano | 2 + 1 | Sprint 2 / 3 | Todo |
| **FR-U04** | Traccia passo-passo del calcolo della giocata coerente con il punteggio | 1 + 3 | Sprint 4 | Todo |
| **FR-U05** | Scarto 1..5 carte entro `DiscardsRemaining` con aggiornamento Joker reattivi allo scarto | 2 + 1 | Sprint 2 / 3 | Todo |
| **FR-U06** | Riordino dei Joker posseduti (`SwapJokers`) in `InEncounter` e `InShop` | 3 + 1 | Sprint 2 / 3 | Todo |
| **FR-U07** | Riepilogo `CashOut` al superamento del Blind e transizione a `InShop` o `Victory` | 2 + 3 | Sprint 2 / 3 | Todo |
| **FR-U08** | Visualizzazione offerte dello `Shop` (nome, prezzo, descrizione) e acquisto (`Buy`) | 2 + 3 | Sprint 2 / 4 | Todo |
| **FR-U09** | Vendita di un Joker posseduto nello `Shop` (`Sell`) | 2 + 3 | Sprint 3 | Todo |
| **FR-U10** | `Reroll` con costo crescente (`$5`, `$6`, ...) e uscita dallo `Shop` (`LeaveShop`) | 2 + 3 | Sprint 3 / 4 | Todo |
| **FR-U11** | Stati terminali `Victory` e `GameOver` con riepilogo finale e blocco altre mosse | 3 | Sprint 3 | Todo |
| **FR-U12** | Salvataggio automatico e ripresa della `Run` (file JSON su JVM, `localStorage` su Browser) con validazione | 3 + 2 | Sprint 3 / 4 | Todo |

## Requisiti di sistema (FR-S)

| ID | Sintesi | Parte | Sprint target | Stato |
| --- | --- | --- | --- | --- |
| **FR-S01** | Progressione 8 Ante × 3 Blind e formula `targetChips` | 3 | Sprint 3 | Todo |
| **FR-S02** | Mazzo da 52 carte, 3 zone disgiunte, conservazione carte e refill | 2 | Sprint 2 / 3 | Todo |
| **FR-S03** | Classificazione delle 10 mani di poker e isolamento `ScoringCards` | 1 | Sprint 2 | Todo |
| **FR-S04** | Pipeline deterministica a 4 fasi `Chips × Mult` | 1 | Sprint 3 / 4 | Todo |
| **FR-S05** | Catalogo Joker basato su regole + persistenza ordine e contatori | 1 + 3 | Sprint 3 / 4 | Todo |
| **FR-S06** | Economia: denaro iniziale `$4`, formula `CashOut`, Shop uniforme (2 slot, no doppioni), limite 5 Joker, `Reroll` | 2 | Sprint 3 / 4 | Todo |
| **FR-S07** | Determinismo `RngState` cross-platform e validazione integrale dei salvataggi | Condiviso + 3 + 2 | Sprint 1 / 4 | In progress |

## Requisiti non funzionali e SPE (NFR / IR)

| ID | Sintesi | Sprint target | Stato |
| --- | --- | --- | --- |
| **NFR-01** | Identità 100% tra JVM e JS a parità di `RunSeed` e mosse | Sprint 1 / 4 | In progress (`RngState` verificato) |
| **NFR-02** | Impossibilità di stati illegali, scritture atomiche, property-based tests | Sprint 3 / 4 | Todo |
| **NFR-03** | Valutazione giocata `< 50 ms` su entrambe le piattaforme | Sprint 4 | Todo |
| **NFR-04** | Fat JAR standalone su JVM + Browser SPA statica senza server | Sprint 5 | In progress (CI build già presente) |
| **NFR-05** | Usabilità minimale CLI e Browser (errori chiari, indici, traccia leggibile) | Sprint 4 | Todo |
| **NFR-06** | Core condiviso senza duplicazione di dominio tra JVM e JS | Sprint 1..5 | In progress (`ArchitectureTest`) |
| **NFR-07** | Test eseguibili in locale e in parallelo | Sprint 1..5 | Done (base attiva) |
| **IR-01..07** | Scala 3, multi-piattaforma, DDD/Esagonale, Conventional Commits, SemVer/release, CI, lockfile, licenza | Sprint 1 / 5 | In progress (mancano Docker, GitHub Pages, `AI-DECLARATION.md` / `AGENTS.md`) |
| **IR-08** | Processo SCRUM-inspired tracciato in `process/` | Sprint 1..5 | In progress |
