# Requisiti dei Corsi (PPS + SPE)

Questo documento raccoglie i vincoli ufficiali dei due corsi universitari coperti dal progetto **Mini-Balatro** (Alma Mater Studiorum - Università di Bologna, a.a. 2025/2026), più le convenzioni di backlog adottate dal team.
Serve come riferimento condiviso per il team e per eventuali agenti nel repository; non fa parte dei capitoli della relazione compilati da `docs/report/0*.md`.

---

## 1. Paradigmi di Programmazione e Sviluppo (PPS)

### Svolgimento e codice
- **Carico stimato:** 60 ore di sviluppo per studente (estendibili a circa 5 sprint per coprire anche i requisiti SPE).
- **Responsabilità individuale:** ogni studente è interamente responsabile di requisiti/specifica, design architetturale e relazione finale; è inoltre responsabile di una propria parte di design di dettaglio e implementazione (sottoinsieme di classi a cui ha contribuito maggiormente).
- **Linguaggio e stile:** progetto sviluppato **prevalentemente in Scala** in modo idiomatico (programmazione dichiarativa e funzionale, meccanismi avanzati di Scala 3 come DSL interni, opaque types, ADT, testing automatizzato di qualità; evitare codice Java-like).
- **Filosofia:** *"less, but advanced"* (valorizzati i meccanismi avanzati visti a lezione rispetto alla quantità grezza di codice).

### Repository, build e consegna
- **Nome repository:** `PPS-24-<acronimo>` (`PPS-24-Mini-Balatro`), sviluppato in modalità cooperativa con Git e sbt (o Gradle).
- **GitHub Releases:** alla consegna devono contenere:
  1. Il **PDF della relazione** (compilato in CI da file Markdown in `docs/report/0*.md`).
  2. I **Fat JAR eseguibili** dell'applicazione, eseguibili su Linux (ed eventualmente Windows/macOS) senza altri file o risorse esterne al JAR. Per deployment più complessi è necessario concordarli con i docenti.
- **Sorgenti:** una volta clonato, il repository deve essere eseguibile direttamente in `sbt` e importabile in IntelliJ IDEA.

### Capitoli obbligatori della relazione
1. **Processo di sviluppo adottato** (divisione in itinere dei task, meeting/interazioni, revisione, strumenti di test/build/CI).
2. **Requirement specification** (requisiti di business, modello di dominio, requisiti funzionali utente e di sistema, requisiti non funzionali, requisiti di implementazione). Deve descrivere il comportamento esterno in modo abbastanza completo e rigoroso da rendere equivalenti due implementazioni indipendenti.
3. **Design architetturale** (architettura complessiva, pattern architetturali, eventuali componenti distribuiti, scelte tecnologiche cruciali, con pochi ma efficaci diagrammi).
4. **Design di dettaglio** (scelte di design rilevanti, pattern di progettazione, organizzazione del codice, con pochi ma efficaci diagrammi).
5. **Implementazione** (una sotto-sezione per studente su cosa ha realizzato/co-realizzato e sugli aspetti implementativi rilevanti, es. meccanismi avanzati di Scala).
6. **Testing** (tecnologie, copertura, metodologia, esempi rilevanti).
7. **Retrospettiva** (andamento dello sviluppo, backlog, iterazioni, commenti finali). È l'unica sezione che racconta aneddoti di ciò che è successo in itinere; tutte le altre fotografano il risultato finale.

### Processo SCRUM-inspired
- Ruoli interni al team (es. committente/esperto di dominio e Product Owner, entrambi anche sviluppatori).
- Primo sprint organizzativo (build, requisiti base, architettura, durata sprint, Definition of Done, cadenza meeting).
- Sprint brevi da circa 15 ore/settimana (circa 4 sprint per PPS, fino a 5 con SPE), ciascuno con risultati tangibili.
- File di processo versionati nella cartella `process/` (product backlog, sprint backlog, brevi report di inizio/fine sprint).

---

## 2. Software Process Engineering (SPE)

### Requisiti fondamentali (Must Feature)
- **Domain-Driven Design (DDD)** completo (strategico e tattico).
- **Processo di sviluppo chiaro e pratiche DevOps.**
- **Automazione completa (CI/CD).**
- **Deploy automatizzato tramite containerizzazione e/o orchestrazione.**
- **Almeno 2 piattaforme target** con runtime distinti (es. JVM + JS/Browser, oppure JVM + Go/native). Due target sono distinti se girano su runtime diversi; due target con solo build system diverso sullo stesso runtime (es. Scala/sbt + Java/Gradle sulla JVM) non contano come piattaforme distinte.

### Quality Checklist SPE

#### DVCS
- Adozione di un DVCS (Git).
- Convenzione di commit coerente (*Conventional Commits*).
- Strategia di branching/forking coerente e adeguata alla dimensione del team.
- Commit coerenti e atomici.
- Strategia di merge motivata.

#### Versioning
- Specifiche API (es. OpenAPI/Swagger, `.proto`), se presenti, versionate.
- Route di eventuali web server versionate.
- Release versionate con calcolo automatico della versione (*Semantic Versioning 2.0.0* via `semantic-release`).
- Esistenza di release multiple.

#### Project Structure & Licensing
- Dipendenze dichiarate formalmente (con locking dove ragionevole) e aggiornate automaticamente (es. Renovate).
- Build automation adeguata a tutte le piattaforme target.
- `README.md` chiaro in ogni repository.
- File `LICENSE` nel repository e motivazione della scelta nella relazione (`GPL-3.0-only`).

#### Quality Assurance (QA)
- Test automatici: unitari, di integrazione ed end-to-end / di sistema.
- Uso di containerizzazione per test di integrazione o di sistema (ove applicabile).
- Suite di test eseguibili in parallelo senza conflitti ed eseguibili in locale senza pipeline CI/CD.
- Calcolo automatico della test coverage, con copertura finale riportata e commentata.
- Analisi statica attiva (`scalafmt`, `scalafix`, `-Werror`).

#### DevOps
- Pipeline CI/CD attive con matrici (OS / JDK).
- Esecuzione dell'intera suite di test in CI/CD.
- Rilascio automatico degli artefatti sui repository target (es. GitHub Releases + artefatti di piattaforma).
- Configurazione sicura per eventuali Pull Request da fork esterni.

#### Domain-Driven Design (DDD)
- **Domain** e **Bounded Context** chiaramente identificati.
- **Entity**, **Value Object** e **Aggregate Root** modellati secondo DDD.
- **Repository**, **Service** e **Factory** modellati secondo DDD.
- Utilizzo motivato dei **Model Integrity Patterns** (Context Map: `Shared Kernel`, `Customer-Supplier`, `Conformist`, `Anti-Corruption Layer`).
- Design complessivo coerente con **Hexagonal Architecture** (ove applicabile).

#### Requirements
- Requisiti raccolti e categorizzati (funzionali vs non funzionali).
- Scenari descritti tramite **User Stories**.
- **Definition of Done** definita per ogni requisito.

#### Multi-platform
- Almeno 2 piattaforme target.
- **La piattaforma dominante non può superare il 75% della dimensione complessiva del progetto.**
- Codice specifico delle diverse piattaforme chiaramente partizionato.
- Entità core condivise definite in modo da minimizzare la duplicazione e mantenere coerenza progettuale.

#### AI Exploitation
- La relazione dichiara chiaramente per cosa e come è stata usata GenAI (oppure che non è stata usata).
- File `AI-DECLARATION.md` nella root del repository conforme a `https://ai-declaration.md/`.
- File `AGENTS.md` nella root del repository conforme a `https://agents.md/` (se si usano agenti).
- Eventuali skills usate dagli agenti documentate e motivate nella relazione.

---

## 3. Convenzioni di Product Backlog e Sprint Backlog

| Livello | Dove vive | Formato | Unità di stima | Chi lo gestisce |
| :--- | :--- | :--- | :--- | :--- |
| **Epic (Macro Item)** | Fondo del Product Backlog | Segnaposto di 1-2 righe | T-shirt size (`S`, `M`, `L`, `XL`) | Product Owner (ordina per urgenza) |
| **Sprint-Ready User Story** | Cima del Product Backlog $\rightarrow$ Sprint Backlog | *As a / I want / So that* + Acceptance Criteria | Story Points Fibonacci (`1, 2, 3, 5, 8`) | PO (definisce) e Developer (stimano e raffinano) |
| **Technical Task** | Dentro lo Sprint Backlog (sotto una Story) | Azione breve di sviluppo (es. test su `Deck.shuffle`) | Ore residue opzionali | Developer |

- **Ordine:** gli elementi più urgenti stanno in cima al Product Backlog.
- **Stima incerta (`?`):** se durante la stima emerge `?`, i requisiti sono poco chiari e si fa un chiarimento rapido con il Product Owner prima di rivotare.
- **Velocity e riporto:** a fine sprint si sommano gli Story Points delle sole storie che rispettano integralmente la Definition of Done (le storie incomplete valgono 0 e passano allo sprint successivo). La media mobile degli ultimi 2-3 sprint fa da tetto per lo sprint successivo.
