# Sprint 2 — Versione Minima End-to-End (14–20 dicembre 2026)

## Obiettivo dello sprint

Implementare una versione minima di ciascuna delle 3 parti che si colleghi attraverso le interfacce fissate nello Sprint 1, fino a far passare un test automatico di partita minima (`NewRun` → primo `CashOut` → acquisto di un Joker → secondo Blind) e pubblicare la prima pre-release beta (`1.0.0-beta.N`) da `develop`.

## Report di inizio sprint (14–15 dicembre 2026)

- **Prerequisiti in chiusura:** merge su `develop` delle PR #6, #7, #8 e della cartella `process/`.
- **Decisioni aperte da chiudere nella prima call di sprint:**
  1. **Assegnazione delle 3 parti:** confermare chi prende Parte 1, Parte 2 e Parte 3.
  2. **Banner e Raised Fist:** scegliere se sostituire i due Joker, usare condizioni più ricche con i 5 effetti attuali, oppure estendere il sistema di regole con quantità dipendenti dallo stato.
  3. **Task SPE residui:** assegnare Docker (container terminale + test), pubblicazione della pagina web statica (GitHub Pages) e stesura condivisa di `AI-DECLARATION.md` / `AGENTS.md`.
  4. **Domanda per i docenti:** chiarire come si calcola la quota del 75% della piattaforma dominante.

## Sprint Backlog

### Parte 1 — Scoring (`scoring/`) — Owner: TBD

| Attività | Requisiti | Stato |
| --- | --- | --- |
| Riconoscimento delle 10 mani di poker e isolamento `ScoringCards` (`Scoring.classify`) | FR-S03 | Todo |
| Calcolo base `Chips × Mult` di mano e carte giocate (`Scoring.play`, Joker ancora inattivi) | FR-S04 | Todo |
| Stub `Scoring.discard` e formattazione base carte/traccia (`ScoringView`) | FR-U02, FR-U05 | Todo |
| Test unitari sulle 10 mani (inclusa scala `A-2-3-4-5`, no wrap-around, ordine *kicker*) | FR-S03 | Todo |

### Parte 2 — Encounter, Economy e Browser (`encounter/`, `economy/`, `js-app`) — Owner: TBD

| Attività | Requisiti | Stato |
| --- | --- | --- |
| `Encounter.start`: mescolamento deterministico con `RngState`, distribuzione 8 carte | FR-S02 | Todo |
| `Encounter.play` e `Encounter.discard`: validazione indici (1..5, unici, validi), spostamento carte e aggiornamento punteggio/budget | FR-U03, FR-U05 | Todo |
| `CashOut.of` minimo (almeno `BlindReward`) e `Shop.open` / `Shop.buy` con 2 Joker non posseduti | FR-U07, FR-U08 | Todo |
| Test unitari su conservazione delle 52 carte, errori di selezione e acquisto nello shop | FR-S02, FR-U08 | Todo |

### Parte 3 — Progression e Terminale (`progression/`, `jvm-app`) — Owner: TBD

| Attività | Requisiti | Stato |
| --- | --- | --- |
| `Run.start` e `Run.handle` con l'intera tabella fase × mossa (`InEncounter`, `InShop`, `Victory`, `GameOver`) | FR-U01, FR-U06, FR-U11 | Todo |
| `Catalog` iniziale (prezzi e descrizioni, senza rarità) e `Game` con `RunRepository` in memoria | FR-S05, FR-U08 | Todo |
| `Command.parse`, `RunView.render` / `message` e loop minimo del terminale (`jvm-app`) | FR-U02, NFR-05 | Todo |
| Test di integrazione end-to-end della partita minima (`NewRun` → `CashOut` → `Buy` → `LeaveShop`) | Obiettivo Sprint 2 | Todo |

## Criterio di completamento dello sprint

- Il test automatico della partita minima passa su JVM e Scala.js (`sbt fmtCheck lint dependencyLockCheck test`).
- Prima pre-release beta (`1.0.0-beta.N`) pubblicata automaticamente su `develop`.
- Report di fine sprint aggiunto in fondo a questo file.

## Report di fine sprint

*(Da compilare a chiusura dello Sprint 2, 20 dicembre 2026.)*
