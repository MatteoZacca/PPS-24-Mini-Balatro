# 1. Development Process

## 1.1 Metodologia Agile, Ruoli e Divisione dei Task

## 1.2 Meeting, Interazioni e Tracciamento del Processo

## 1.3 Revisione dei Task e Definition of Done (DoD)

Nessun task viene integrato direttamente nei branch principali. Ogni modifica segue un flusso strutturato di revisione:

1. Apertura di una **Pull Request** dal branch di task verso `develop`, collegata alla relativa *Issue* di GitHub Projects.
2. Superamento obbligatorio di tutti i check automatici della pipeline CI (formattazione `scalafmt`, verifica degli header di licenza `sbt-header`, analisi statica `scalafix`, suite di test JVM/Scala.js su matrice multi-OS/multi-JDK, assemblaggio del Fat JAR, coverage e conformità del titolo PR a *Conventional Commits*); la compilazione della relazione PDF e la verifica del lockfile `package-lock.json` vengono eseguite nella pipeline di rilascio (`release.yml`).
3. **Peer Review** da parte di almeno un altro membro del team.

Un requisito si considera **Done** solo quando soddisfa la **DoD Globale** definita nella Sezione 2.3 (criteri di accettazione coperti da test paralleli eseguibili anche in locale, analisi statica senza errori, PR approvata con commit conforme a *Conventional Commits*, documentazione e backlog allineati).

## 1.4 Strategia DVCS, Branching e Merge

Il codice sorgente e la documentazione sono tracciati tramite **Git** sul repository GitHub **`PPS-24-Mini-Balatro`**.

### Modello di Branching
È stato adottato un modello a tre livelli semplificato:

- **`main` (protetto):** Rappresenta lo stato stabile e rilasciabile del software. Ogni promozione su `main` corrisponde a un punto di rilascio stabile verificato (`X.Y.Z`) gestito da `semantic-release`.
- **`develop` (protetto):** Branch di integrazione continua dello sprint corrente, su cui convergono tutti i task completati e verificati prima della promozione in produzione; ogni integrazione rilasciabile pubblica automaticamente una *pre-release* (`X.Y.Z-beta.N`).
* **Branch di task a vita breve (diramati da `develop`):** Nominati con prefisso semantico coerente con il tipo di intervento (`feat/<nome>`, `fix/<nome>`, `refactor/<nome>`, `docs/<nome>`, `test/<nome>`, `ci/<nome>`), creati per un singolo task atomico ed eliminati dopo il merge.

### Commits Convention
Tutti i commit adottano la specifica **Conventional Commits** (`type[(scope)][!]: description` con eventuale footer `BREAKING CHANGE:`), documentata operativamente nel file `CONTRIBUTING.md`:

* **Tipi adottati e impatto sul versionamento:**

| Tipo | Descrizione | Esempio in *Mini-Balatro* | Impatto SemVer |
| :--- | :--- | :--- | :---: |
| `feat` | Introduce una nuova funzionalità visibile all'utente o una nuova capacità applicativa/di dominio. | `feat(scoring): implementare la pipeline deterministica Chips x Mult` | `MINOR` |
| `fix` | Corregge un bug o un comportamento errato nel codice di produzione senza introdurre nuove funzionalità. | `fix(encounter): impedire lo scarto con DiscardsRemaining pari a zero` | `PATCH` |
| `perf` | Migliora le prestazioni o l'efficienza computazionale a parità di comportamento funzionale. | `perf(scoring): ottimizzare la classificazione delle combinazioni PokerHand` | `PATCH` |
| `docs` | Aggiunge o aggiorna esclusivamente documentazione, commenti Scaladoc o capitoli della relazione. | `docs(report): aggiornare il glossario in 02-requirements.md` | `PATCH` |
| `refactor` | Ristruttura il codice interno (leggibilità, idiomaticità Scala 3, pulizia architetturale) senza alterare funzionalità né correggere bug. | `refactor(economy): estrarre ShopFactory dal servizio applicativo` | *Nessuno* |
| `test` | Aggiunge, estende o corregge suite di test automatici (unitari, property-based, integrazione o E2E) senza modificare il codice di produzione. | `test(scoring): aggiungere proprietà ScalaCheck sulla non-commutatività` | *Nessuno* |
| `style` | Applica modifiche puramente formali o di formattazione che non incidono sulla semantica (es. adeguamento a `scalafmt`, ordinamento import). | `style(shared): applicare formattazione scalafmt sui Value Object` | *Nessuno* |
| `build` | Modifica la configurazione di build, la dichiarazione o il locking delle dipendenze o il packaging degli artefatti. | `build(deps): aggiornare la versione di Laminar in build.sbt` | *Nessuno* |
| `ci` | Modifica i workflow, gli script o le matrici delle pipeline di Continuous Integration e Continuous Delivery. | `ci(workflows): aggiungere matrice Windows e macOS in ci.yml` | *Nessuno* |
| `chore` | Esegue attività di manutenzione ordinaria del repository o tracciamento di processo che non toccano sorgenti, test o pipeline. | `chore(process): registrare sprint-2-review.md` | *Nessuno* |

* **Breaking Changes (`!` / `BREAKING CHANGE:`):** L'aggiunta del carattere `!` prima dei due punti (es. `feat!(storage): ...`) oppure la presenza del footer `BREAKING CHANGE:` segnala una modifica incompatibile rispetto alla *Public API* dichiarata e innesca automaticamente l'incremento di versione `MAJOR`.
* **Scope ammessi:** `scoring`, `encounter`, `economy`, `progression`, `shared`, `jvm`, `js`, `e2e`, `ci`, `report`, `process`, `readme`, `contributing`, `license`, `deps`, `release`, `version`.

### Merge Strategy
La strategia di merge si differenzia in base alla natura del branch sorgente:

* **Da branch di task a `develop` — *Rebase and Merge* (con commit atomici) o *Squash and Merge*:** Per i branch di task brevi e successivamente eliminati, i commit vengono consolidati (tramite *Squash* sulla PR oppure *interactive rebase* locale prima del *Rebase and Merge*) affinché ogni task produca commit coerenti, atomici e conformi a *Conventional Commits*.
* **Da `develop` a `main` — *Merge Commit* (`--no-ff`, mai *Squash*):** Un *Merge Commit* preserva sia l'allineamento storico tra `develop` e `main`, sia la visibilità integrale di tutti i commit `feat`/`fix`/`BREAKING CHANGE` necessari al calcolo automatico della versione e alla generazione del changelog. Subito dopo il tagging stabile su `main`, una PR di riallineamento `main` → `develop` (anch'essa tramite *Merge Commit*) propaga il tag stabile su `develop` per le successive pre-release.

## 1.5 Software Versioning

- **Dichiarazione della *Public API*:** Ai fini di Semantic Versioning 2.0.0, la *Public API* di *Mini-Balatro* comprende:
  1. I flag da riga di comando e la grammatica dei comandi interattivi della CLI.
  2. Lo schema JSON dei salvataggi persistiti (`RunSnapshotDto`, versionato tramite campo `schemaVersion`).
  3. Le interfacce pubbliche del modulo `core` e i tipi del *Published Language*.

Il progetto adotta **Semantic Versioning 2.0.0** (`MAJOR.MINOR.PATCH[-PRERELEASE][+BUILD]`) con politica **no-retract** (un artefatto rilasciato non viene mai sovrascritto o ritirato; eventuali correzioni generano una nuova versione).

* **Calcolo Automatico della Versione e Canali di Rilascio:**
  * **Pre-release su `develop` (`X.Y.Z-beta.N`):** Durante gli sprint, ogni integrazione rilevante (`feat`, `fix`, `perf`, `docs`) su `develop` innesca `semantic-release` in modalità pre-release (`1.0.0-beta.1`, `1.0.0-beta.2`, ...). In conformità con Semantic Versioning 2.0.0, l'identificativo di pre-release segnala esplicitamente uno stato instabile prima del consolidamento della *Public API*, garantendo al contempo rilasci multipli verificabili lungo tutto il ciclo di sviluppo.
  * **Rilasci stabili su `main` (`X.Y.Z`):** La promozione di `develop` su `main` tramite *Merge Commit* avviene al consolidamento della *Public API* e dell'MVP completo (rilascio `1.0.0`), e successivamente per ogni incremento stabile (`MINOR`, `PATCH` o `MAJOR`).
  * **Build locali e Pull Request (non rilasciate):** `build.sbt` deriva automaticamente una versione SemVer-compatibile dallo stato DVCS tramite `git describe` (`T-C+H` / `T.C+H`), garantendo la tracciabilità di ogni artefatto intermedio.

## 1.6 Strumenti di Build, Qualità del Software e CI/CD

### Build Multi-Piattaforma
Il build system è gestito tramite **sbt `1.13.2`** e **Scala `3.10.1`**, organizzato in tre moduli principali:
- **`core` (`sbt-scalajs` / `sbt-scalajs-crossproject`):** Cross-compilato per JVM e Scala.js, ospita dominio e layer applicativo puri.
- **`jvm-app` (`sbt-assembly`):** Produce un Fat JAR eseguibile auto-contenuto (`mini-balatro-<version>.jar`).
- **`js-app` (`ScalaJSPlugin`):** Compila il bundle browser ottimizzato tramite `jsApp/fullLinkJS`.

### Quality Gates Locali e Analisi Statica
La coerenza stilistica e l'idiomaticità funzionale sono imposte tramite alias sbt condivisi tra sviluppo locale e CI:
- **Compilazione rigorosa:** I flag `-deprecation`, `-feature`, `-unchecked`, `-Wunused:all` e `-Werror` trasformano ogni warning in errore bloccante.
- **Formattazione e licenze (`sbt fmtCheck`):** Verifica congiuntamente `sbt-scalafmt` (dialetto `scala3`, `maxColumn = 100`) e la presenza degli header GPLv3 (`sbt-header`).
- **Analisi statica (`sbt lint`):** Esegue `sbt-scalafix` (con `SemanticDB` abilitato) applicando `OrganizeImports`, `RedundantSyntax` e il divieto esplicito di costrutti non idiomatici (`var`, `null`, `return`, `while`).
- **Test e coverage (`sbt test`, `sbt coverageJvm`):** Suite `MUnit` eseguite in parallelo su JVM e Scala.js (via Node.js 22), con report di copertura JVM tramite `sbt-scoverage`.

### Pipeline CI/CD (GitHub Actions)
- **Continuous Integration (`.github/workflows/ci.yml`):** Attivata su ogni Pull Request e sui push verso `develop`/`main` con permessi minimi (`contents: read`). Esegue:
  1. **`Format and lint`:** `sbt fmtCheck lint` su Ubuntu/JDK 21, configurando Coursier sul mirror Google di Maven Central (`mirror.properties`) con `COURSIER_MAX_THROTTLE_WAIT=30s` per mitigare eventuali rallentamenti da rate-limiting HTTP 429 sui runner condivisi.
  2. **`Test`:** Matrice `ubuntu-latest`/`windows-latest` × JDK `17`/`21` che esegue `sbt test` (JVM + Scala.js) e verifica l'assemblaggio del Fat JAR (`jvmApp/assembly`) su JDK 21.
  3. **`Coverage`:** Genera e carica come artefatto il report Scoverage (`coverage-report`).
  4. **`Conventional PR title`:** Valida la conformità del titolo PR a *Conventional Commits* per i merge verso `develop`.
- **Continuous Delivery (`.github/workflows/release.yml`):** Attivata sui push su `develop` e `main` (`cancel-in-progress: false`). Dopo il job `verify` (`sbt fmtCheck lint test`), clona la storia Git completa (`fetch-depth: 0`), installa le dipendenze bloccate (`npm ci`) e avvia `semantic-release`, che invoca `scripts/build-release.sh` per compilare e allegare alla GitHub Release il Fat JAR versionato, lo ZIP Scala.js e i PDF delle relazioni PPS e SPE generati via `pandoc`/`LaTeX`.

## 1.7 Scelta della Licenza
Distribuire software senza una licenza esplicita lo lascia integralmente coperto da copyright, rendendolo di fatto legalmente inutilizzabile da terzi; allo stesso modo, redigere una licenza personalizzata senza supporto legale espone al rischio di conflitti con normative nazionali differenti. Per questo motivo il team ha adottato una licenza FOSS consolidata: la **GNU General Public License v3.0 (`GPL-3.0-only`)**.

#### Motivazione della Scelta e Confronto con le Alternative

La scelta della **GNU GPLv3** risponde all'obiettivo di garantire che *Mini-Balatro* rimanga software libero (*free as in speech*) e *open source* lungo l'intero ciclo di vita di eventuali opere derivate: grazie al meccanismo di **copyleft forte**, chiunque modifichi o ridistribuisca il progetto è tenuto a rilasciare le modifiche sotto una licenza compatibile, preservando le stesse libertà originarie.
(Nota: Siccome GPLv3 riguarda prettamente il codice sorgente, è possibile adottare Creative Commons licenses per artefatti documentali e risorse grafiche separate)
Sono state valutate e scartate le seguenti alternative:

#### Compatibilità delle Dipendenze e Distribuzione

* **Dipendenze di ecosistema:** La toolchain e le librerie adottate (`Scala 3`, `Scala.js`, `MUnit`, e le dipendenze previste con licenze Apache 2.0, MIT o BSD) risultano compatibili con la licenza GPLv3 (a differenza della GPLv2, la GPLv3 è compatibile con Apache 2.0). Il team evita l'introduzione di dipendenze *runtime* con licenze incompatibili.
* **Distribuzione dei binari:** Gli artefatti compilati pubblicati nelle GitHub Releases (JVM Fat JAR e bundle Scala.js) sono distribuiti direttamente accanto ai tag Git del codice sorgente corrispondente e accompagnati dal testo integrale della licenza.
* **Risorse di terze parti:** Sebbene il design sia ispirato a *Balatro*, il repository non include asset grafici, audio o marchi registrati dell'opera commerciale originale.

#### Applicazione Tecnica e Verifica Automatica in CI

Per evitare configurazioni legate a un singolo IDE (come i profili locali di IntelliJ IDEA, inefficaci per collaboratori su altri editor) e prevenire dimenticanze durante gli sprint, la gestione della licenza è stata automatizzata a livello di build e pipeline:

1. **Testo integrale (`LICENSE`):** Il file `LICENSE` nella root contiene il testo ufficiale e inalterato della GNU GPLv3, referenziato esplicitamente nel `README.md`.
2. **Header automatizzati (`sbt-header`):** Il plugin `com.github.sbt:sbt-header` in `project/plugins.sbt` e la chiave `ThisBuild / headerLicense` in `build.sbt` applicano in modo uniforme l'intestazione di copyright GPLv3 a tutti i sorgenti Scala (`Compile` e `Test`, JVM e JS) tramite l'alias `sbt headerCreate`, documentato in `CONTRIBUTING.md`.
3. **Controllo bloccante in CI/CD:** Il task `headerCheckAll` è integrato nell'alias `fmtCheck` (`scalafmtCheckAll; scalafmtSbtCheck; headerCheckAll`), eseguito su ogni Pull Request (`.github/workflows/ci.yml`) e prima di ogni rilascio (`.github/workflows/release.yml`).
4. **Coerenza dei metadati:** L'identificativo SPDX `GPL-3.0-only` è dichiarato in modo allineato in `build.sbt` (`ThisBuild / licenses`) e `package.json` (`"license": "GPL-3.0-only"`).

## 1.8 Dichiarazione sull'Uso di Strumenti GenAI e Agenti
