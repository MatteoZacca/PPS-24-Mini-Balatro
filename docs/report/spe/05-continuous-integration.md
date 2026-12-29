# 5. Continuous Integration, DevOps, and Workflow Automation

## 5.1 Build Matrix and Cross-Platform Portability

Because Mini-Balatro targets both the JVM (`jvm-app`, `coreJVM`) and the browser via Scala.js (`js-app`, `coreJS`), verifying portability across operating systems and runtime versions is essential.

### Matrix Configuration

The shared verification workflow (`.github/workflows/verify.yml`) defines a dynamic **build matrix** that generates the Cartesian product of supported operating systems and Java runtimes when invoked by `.github/workflows/ci.yml` (`full-matrix: true`):

* **Operating Systems:** `ubuntu-latest` and `windows-latest`.
* **JDK Versions:** Temurin JDK `17` and `21`.
* **JavaScript Runtime:** Node.js `22` with `jsdom` (installed via `npm ci`) to execute Scala.js DOM tests in a headless browser environment.

Key engineering choices in the matrix:

1. **Non-destructive failure reporting (`fail-fast: false`):** A failure on one OS/JDK combination does not cancel sibling matrix jobs, ensuring full diagnostic visibility across all environments.
2. **Conditional packaging (`if: inputs.full-matrix && matrix.java == 21`):** Because GitHub Actions matrices do not natively exclude individual steps per combination, Fat JAR packaging (`sbt jvmApp/assembly`) is gated conditionally so it runs once per OS on the target release JDK (21) during CI, and is skipped during `release.yml`'s pre-release gate (where `scripts/build-release.sh` builds the versioned Fat JAR immediately afterward).
3. **Dynamic matrix to prevent check-name collisions:** Rather than maintaining separate `test-quick` and `test-matrix` jobs (which would emit colliding `SKIPPED` and `SUCCESS` status checks under the same name), `verify.yml` uses a single `test` job with `fromJson(...)` expressions:
   ```yaml
   matrix:
     os: ${{ fromJson(inputs.full-matrix && '["ubuntu-latest", "windows-latest"]' || '["ubuntu-latest"]') }}
     java: ${{ fromJson(inputs.full-matrix && '[17, 21]' || '[21]') }}
   ```
   This eliminates duplicate check names and produces zero `SKIPPED` jobs in both `ci.yml` and `release.yml`.
4. **OS sampling trade-off:** `macos-latest` is omitted from the matrix to keep CI runner consumption bounded; Linux and Windows provide representative coverage of POSIX and Windows path/shell semantics.

## 5.2 Security, Secrets, and Pull Request Isolation

In open-source repositories, Pull Requests from forks represent untrusted code that could attempt to exfiltrate secrets (e.g., via `printenv`). Mini-Balatro enforces strict privilege boundaries between CI and CD:

* **Least-Privilege CI (`ci.yml` and `verify.yml`):** Both workflows declare `permissions: contents: read` and require no repository secrets. Untrusted Pull Requests can execute the full build and test suite without access to write tokens or deployment credentials.
* **Isolated Release Pipeline (`release.yml`):** Write permissions (`contents: write`, `issues: write`, `pull-requests: write`) and `GITHUB_TOKEN` usage for `semantic-release` are restricted strictly to `on: push` events on the protected `main` and `develop` branches—never on `pull_request`. Additionally, `actions/checkout@v7` sets `persist-credentials: false` so Git push operations authenticate exclusively through the explicitly scoped `GITHUB_TOKEN`.
* **In-Memory GPG Signing (Evaluated and Deferred):** Storing armored GPG private keys (`gpg --armor --export-secret-key`) as CI secrets and loading them in memory when `CI=true` is standard practice when publishing libraries to Maven Central. Because Mini-Balatro distributes standalone artifacts via GitHub Releases rather than Maven Central, in-memory GPG signing is currently unnecessary overhead.

## 5.3 DRY Workflow Architecture: Composite Actions and Reusable Workflows

To prevent configuration drift across jobs and workflows, Mini-Balatro applies both DRY mechanisms provided by GitHub Actions: a **local Composite Action** for shared step sequences and a **Reusable Workflow** for shared job graphs.

### 1. Local Composite Action (`.github/actions/setup-project/action.yml`)

Every build job across `ci.yml`, `verify.yml`, and `release.yml` requires the same runner initialization. Extracting this setup into `.github/actions/setup-project/action.yml` (`runs: using: "composite"`) centralizes:

* **JDK & sbt setup:** `actions/setup-java@v6` (Temurin distribution with `cache: sbt`) and `sbt/setup-sbt@v1`.
* **Maven Central Rate-Limit Mitigation (Linux):** Writes `~/.config/coursier/mirror.properties` pointing Coursier to Google's Maven Central mirror (`if: runner.os == 'Linux'`), paired with `COURSIER_MAX_THROTTLE_WAIT: "30s"`, preventing HTTP 429 stalls on shared GitHub runners without affecting Windows runners.
* **Optional Node.js & `npm ci`:** Controlled by `with-node` (default `"false"`) and `node-version` (default `"22"`).

Key composite-action design constraints respected:

* **Caller-side checkout:** `actions/checkout@v7` remains in the calling workflows because GitHub Actions must check out the repository before reading `./.github/actions/setup-project`, and `release.yml` requires `fetch-depth: 0`.
* **Explicit shell declaration:** Every `run:` step declares `shell: bash` (mandatory in composite actions, portable across Ubuntu and Windows Git Bash).
* **String-typed inputs:** Conditional steps compare boolean inputs as strings (`if: inputs.with-node == 'true'`).
* **Coupled `npm ci`:** No separate `run-npm-ci` input is exposed because every job enabling Node.js (`jsdom` tests and `semantic-release`) also requires `npm ci`; this rationale is documented inline in `action.yml`.
* **Why Composite over Docker or JavaScript Actions:** Docker container actions run only on Linux (incompatible with the `windows-latest` matrix), while JavaScript actions require maintaining a separate Node bundle. A Composite Action provides cross-OS portability in pure YAML.

### 2. Reusable Workflow (`.github/workflows/verify.yml`)

To guarantee that pre-release verification can never drift from Pull Request checks, `verify.yml` is defined with `on: workflow_call` and shared by both callers:

* **`ci.yml`** calls `./.github/workflows/verify.yml` with `full-matrix: true` alongside `coverage` (`sbt coverageJvm` + artifact upload) and `commit-convention` (`amannn/action-semantic-pull-request@v5` on PRs targeting `develop`).
* **`release.yml`** calls `./.github/workflows/verify.yml` with `full-matrix: false` (default) as a blocking `needs: verify` gate before invoking `semantic-release`.

Key `workflow_call` constraints handled:

* **Local `env:` declaration:** Because GitHub Actions does not propagate caller `env` variables into a called workflow, `COURSIER_MAX_THROTTLE_WAIT: "30s"` is declared locally inside `verify.yml`.
* **Caller-managed `concurrency:`:** `ci.yml` sets `cancel-in-progress: true` to cancel superseded PR runs, whereas `release.yml` sets `cancel-in-progress: false` to protect in-flight releases.
* **Ruleset check-name alignment:** Because `workflow_call` prefixes emitted status checks with the caller job's name, the repository ruleset (`Protect main and develop`) is aligned with `Verify / Format and lint` and `Verify / Test (<os>, JDK <java>)`.

## 5.4 Stale-Build Protection and Manual Dispatch

Software that builds cleanly today can silently break over time due to upstream runner image updates, tool deprecations, or external dependency changes—even when no commits are pushed.

To detect stale builds early, `.github/workflows/ci.yml` configures two additional triggers alongside `push` and `pull_request`:

```yaml
on:
  push:
    branches: [main, develop]
  pull_request:
  schedule:
    - cron: "0 6 * * 1" # Every Monday at 06:00 UTC
  workflow_dispatch:
```

* **`schedule` (weekly cron):** Runs the full verification matrix and coverage suite every Monday at 06:00 UTC on the default branch. *(Caveat: GitHub Actions automatically disables scheduled workflows after 60 days of repository inactivity, making cron less effective for dormant projects.)*
* **`workflow_dispatch`:** Allows maintainers to trigger `ci.yml` on demand for any branch from the GitHub Actions UI or via the **GitHub CLI** (`gh workflow run ci.yml --ref develop`), without pushing dummy commits. The `commit-convention` job is automatically skipped on both `schedule` and `workflow_dispatch` events.

## 5.5 Automated Evolution and Dependency Reproducibility

Mini-Balatro combines automated dependency updates with strict lockfile verification:

* **Dependency Locking (`sbt-dependency-lock` & `package-lock.json`):** Per-module `build.sbt.lock` files (filtering out internal `it.unibo.pps` modules) and `package-lock.json` guarantee reproducible builds. CI enforces both via `sbt dependencyLockCheck` and `npm ci`.
* **Automated Dependency Updates (`renovate.json`):** **Renovate** is configured with `config:recommended`, `:semanticCommits`, `schedule:weekly`, `group:allNonMajor`, and `"baseBranchPatterns": ["develop"]` so automated dependency PRs follow the Gitflow branching model and Conventional Commits.
* **Lockfile Synchronization:** Because Renovate updates `build.sbt` and `project/plugins.sbt` without regenerating `sbt-dependency-lock` files, `CONTRIBUTING.md` documents running `sbt dependencyLockWrite` on Scala dependency update PRs so `dependencyLockCheck` passes cleanly.

## 5.6 Issue and Pull Request Templating

To standardize human-authored contributions and operationalize the project's Definition of Done (DoD), Mini-Balatro defines structured GitHub templates under `.github/`:

* **`.github/ISSUE_TEMPLATE/config.yml`:** Disables unstructured blank issues (`blank_issues_enabled: false`) and links contributors directly to `CONTRIBUTING.md`.
* **`.github/ISSUE_TEMPLATE/bug_report.yml` (YAML Issue Form):** Enforces required fields for platform (`Core`, `JVM`, `Scala.js`, `Build/CI`), Bounded Context (`scoring`, `encounter`, `economy`, `progression`, etc.), version/commit hash, current vs. expected behavior, reproduction steps, and logs/RNG seed.
* **`.github/ISSUE_TEMPLATE/task.yml` (YAML Issue Form):** Captures task type, Bounded Context, User Story, testable Acceptance Criteria, technical boundaries, and a non-blocking DoD tracking checklist.
* **`.github/PULL_REQUEST_TEMPLATE.md`:** Pre-populates PR descriptions with summary, linked issue (`Closes #...`), Conventional Commit type, affected modules, and a runnable local DoD checklist (`npm ci`, `sbt headerCreate scalafmtAll scalafmtSbt`, `sbt fmtCheck lint dependencyLockCheck test`).

*(Note: GitHub loads Issue Forms and PR templates from the repository's default branch.)*

## 5.7 Quality Gates, Tooling, and Planned Extensions

* **Automated Quality Gates:** Every PR is validated for strict Scala 3 compilation (`-Werror`, `-Wunused:all`), formatting (`scalafmt`), GPLv3 headers (`sbt-header`), functional idiomaticity (`scalafix` forbidding `var`, `null`, `return`, `while`), lockfile integrity (`dependencyLockCheck`), cross-platform `MUnit` tests, JVM code coverage (`sbt-scoverage` uploaded as `coverage-report`), and Conventional PR titles.
* **GitHub CLI (`gh`):** Used locally by team members for scriptable issue tracking, PR creation/review (`gh pr checks`, `gh pr merge`), and manual workflow dispatch (`gh workflow run`).
* **Evaluated External QA & FLOSS Extensions:** External reporting services (such as **Codecov.io** for PR coverage diffs or **SonarCloud**/**Codacy** for maintainability metrics), the **OpenSSF (CII) Best Practices Badge** self-certification checklist, and an AI agent context file (`.github/copilot-instructions.md`) are identified as optional next-step enhancements as the domain codebase grows.