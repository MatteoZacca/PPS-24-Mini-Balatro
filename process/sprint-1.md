# Sprint 1 — Sprint Organizzativo (7–13 dicembre 2026)

## Obiettivo dello sprint

Definire requisiti, architettura, build multi-piattaforma, pipeline CI/CD, struttura dei package, parole condivise (`shared/`) e interfacce vuote tra i 4 Bounded Context, così da poter lavorare in parallelo dallo Sprint 2.

## Sprint Backlog

| Attività | Stato | Riferimento |
| --- | --- | --- |
| Requirement Specification v1 (`docs/report/02-requirements.md`) | Done | commit `3b79943`, PR #5 (`InEncounter`) |
| Setup build multi-piattaforma sbt (JVM + Scala.js), scalafmt, scalafix, CI | Done | PR #1 |
| Laminar, uPickle, JSDOM, dependency lockfile e Renovate | Done | PR #3 |
| Workflow Git (`CONTRIBUTING.md`), Conventional Commits, SemVer e release automatiche | Done | PR #4 |
| Licenza GNU GPLv3 e header automatici (`sbt-header`) | In review | PR #6 (approvata, in attesa di rebase su `develop`) |
| Layout cartelle Bounded Context / anelli esagonali + `ArchitectureTest` | In review | PR #7 |
| Shared kernel (`Suit`, `Rank`, `Card`, `BlindType`, `JokerId`, `Dollars`, `RngState`) con test JVM/JS + interfacce vuote (`???`) | In review | PR #8 |
| Proposta sul forum (PPS/SPE) e piano degli sprint | Done | Consegna fissata al 18 gennaio 2027 |
| Cartella `process/` (product backlog e report Sprint 1–2) | In review | Questa PR |

## Report di inizio sprint (7 dicembre 2026)

- **Focus:** allineare il perimetro del gioco (niente Tarot, Planet, potenziamenti o debuff dei Boss; mazzo standard da 52 carte) e impostare l'infrastruttura di repository richiesta da PPS e SPE prima di scrivere logica di dominio.
- **Rischi individuati:** possibili attriti tra i confini dei 4 Bounded Context e divergenze di casualità tra JVM e JavaScript.

## Report di fine sprint (13–15 dicembre 2026)

- **Completato:** build cross-platform JVM/Scala.js funzionante in CI su Ubuntu e Windows (JDK 17 e 21), release automatiche beta su `develop`, lockfile e Renovate, layout dei pacchetti verificato da `ArchitectureTest`, shared kernel completo con `RngState` deterministico verificato identico su JVM e Scala.js, e interfacce vuote per tutti e 4 i contesti.
- **Residui / in chiusura all'inizio dello Sprint 2:**
  - Merge di PR #6 (dopo rebase), PR #7, PR #8 e di questa PR su `develop`.
  - Assegnazione definitiva delle 3 parti di sviluppo (`TBD` in `process/sprint-2.md`).
  - `Banner` e `Raised Fist` chiusi nel design tramite `Amount` (`PerDiscard`, `CardChipsTimes`) e il DSL interno Scala 3 dei Joker in Parte 1 (`ScoringInput` include già `discardsRemaining`).
  - Ripartizione dei task SPE residui (Docker per la CLI, pubblicazione pagina web statica, `AI-DECLARATION.md` e `AGENTS.md`).
