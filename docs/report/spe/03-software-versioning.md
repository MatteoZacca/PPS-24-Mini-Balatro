# 3. Software Versioning

## 3.1 Versioning Scheme: Semantic Versioning 2.0.0

Mini-Balatro adopts **Semantic Versioning 2.0.0 (SemVer)**, where every release identifier follows the structured format:
 
$$\text{MAJOR.MINOR.PATCH}[-\text{PRERELEASE}][+\text{BUILD}]$$

* **`MAJOR`:** Incremented when incompatible changes are introduced to the declared Public API.
* **`MINOR`:** Incremented when new functionality is added in a backward-compatible manner.
* **`PATCH`:** Incremented for backward-compatible bug fixes, performance improvements, or documentation/report updates.
* **`-PRERELEASE` (e.g., `1.0.0-beta.1`):** Signals an unstable pre-release with lower precedence than the corresponding normal version (`1.0.0-beta.1 < 1.0.0`).
* **`+BUILD` (e.g., `+a1b2c3d`):** Build metadata appended to local or Pull Request builds for DVCS traceability; ignored when determining version precedence.

The repository enforces a strict **No-Retract Policy**:
* Once a versioned tag and its associated artifacts are published, they are **never modified, overwritten, or deleted**.
* Any defect, regression, or documentation typo discovered after publication is resolved exclusively by merging a new `fix:` or `docs:` commit, which automatically cuts the next incremental version.
* At the pipeline level, `.github/workflows/release.yml` enforces `cancel-in-progress: false` so an in-flight release can never be aborted mid-publish, preventing partial tags or corrupted releases.

---

## 3.2 Declaration of the Public API

In accordance with **Rule 1 of Semantic Versioning 2.0.0**, a software project using SemVer must explicitly declare what constitutes its Public API. For Mini-Balatro, the Public API comprises:

1. **CLI Interface:** Command-line flags and the interactive command grammar exposed by `jvm-app`.
2. **Persistence Schema:** The JSON schema of persisted game saves (`RunSnapshotDto`, serialized via `upickle` and explicitly versioned through a `schemaVersion` field).
3. **Core Library Surface:** The public interfaces of the cross-platform `core` module (`modules/core/shared`) and the types belonging to the *Published Language*.

Internal refactoring, private implementation details, and non-public UI styling changes do not constitute breaking changes unless they alter one of the three contracts above.

---

## 3.3 Commit Conventions and SemVer Mapping

Version increments are never chosen manually; they are derived deterministically from the Git commit history using the **Conventional Commits** specification:

```text
<type>[(<scope>)][!]: <short imperative description>

[optional body]

[optional BREAKING CHANGE: <description>]
```

### Commit Types and Automated Bump Rules

The mapping between commit types and SemVer increments is codified in `release.config.js` (via `@semantic-release/commit-analyzer` with the `conventionalcommits` preset) and documented in `CONTRIBUTING.md`:

| Type | Purpose | Example in *Mini-Balatro* | SemVer Bump |
| :--- | :--- | :--- | :---: |
| `feat` | Introduces a new user-facing feature or domain capability | `feat(scoring): implement 3-phase Chips x Mult pipeline` | `MINOR` |
| `fix` | Fixes a bug in production code | `fix(encounter): block discard when budget is zero` | `PATCH` |
| `perf` | Improves runtime performance without altering behavior | `perf(scoring): optimize straight flush detection` | `PATCH` |
| `docs` | Adds or updates documentation, Scaladoc, or report chapters | `docs(report): complete context map in chapter 3` | `PATCH` |
| `refactor` | Restructures internal code without behavior changes | `refactor(economy): extract ShopFactory from service` | *None* |
| `test` | Adds or updates automated tests | `test(scoring): add ScalaCheck hand ranking properties` | *None* |
| `style` | Pure formatting/whitespace changes (`scalafmt`) | `style(shared): apply scalafmt to value objects` | *None* |
| `build` | Build system, dependencies, or packaging (`build.sbt`, plugins) | `build(release): bundle web/index.html in Scala.js archive` | *None* |
| `ci` | GitHub Actions workflows, composite actions, or release scripts | `ci(workflows): extract shared verify reusable workflow` | *None* |
| `chore` | Routine maintenance or sprint process tracking | `chore(process): add GitHub YAML issue forms` | *None* |

* **Custom `docs` $\rightarrow$ `PATCH` Rule:** By default, Conventional Commits does not trigger a release for `docs:` commits. Mini-Balatro explicitly maps `docs` to `PATCH` in `release.config.js` so that report-only updates automatically compile and publish an updated PDF report artifact on GitHub Releases. Internal workflow comments and repository templates use `ci:` or `chore:` to avoid cutting empty releases.
* **Breaking Changes (`MAJOR`):** Appending `!` immediately before `:` (e.g., `feat!(storage): migrate save schema to v2`) or including a `BREAKING CHANGE:` footer signals an incompatible Public API change and triggers a `MAJOR` bump.
* **Recommended Scopes:** `scoring`, `encounter`, `economy`, `progression`, `shared`, `jvm`, `js`, `e2e`, `ci`, `report`, `process`, `readme`, `contributing`, `license`, `deps`, `release`, `version`.

To guarantee that the commit history remains machine-readable for `semantic-release`, `.github/workflows/ci.yml` runs the `commit-convention` job (`amannn/action-semantic-pull-request@v5`) on every Pull Request targeting `develop`, blocking merges whose PR title does not conform to the allowed types.

---

## 3.4 Release Channels and Branching Integration

Mini-Balatro integrates automated versioning with its simplified Gitflow branching model through two distinct release channels configured in `release.config.js`:

1. **Beta Pre-Release Channel (`develop` $\rightarrow$ `X.Y.Z-beta.N`):**
   * Every releasable integration (`feat`, `fix`, `perf`, `docs`) merged into the protected `develop` branch triggers `semantic-release` in pre-release mode (`{ name: "develop", prerelease: "beta" }`).
   * This produces sequential pre-releases (`1.0.0-beta.1`, `1.0.0-beta.2`, ...) throughout each sprint, explicitly signaling an unstable pre-1.0 state while guaranteeing continuous, verifiable release artifacts.
2. **Stable Release Channel (`main` $\rightarrow$ `X.Y.Z`):**
   * The protected `main` branch is reserved for stable, release-ready milestones (`1.0.0`, `1.1.0`, `1.1.1`, ...), beginning once the MVP and declared Public API stabilize.
   * Promotions from `develop` to `main` are performed strictly via **Merge Commit (`--no-ff`)**—never *Squash and merge*—so that `semantic-release` retains full visibility over all individual `feat`, `fix`, and `BREAKING CHANGE` commits.
   * Immediately after a stable tag is created on `main`, a back-sync Pull Request (`main` $\rightarrow$ `develop` via Merge Commit) propagates the stable tag back to `develop` so subsequent beta pre-releases increment from the new baseline.

---

## 3.5 DVCS-Based Dynamic Versioning for Local and PR Builds

Version numbers are **never hardcoded** in `build.sbt` or `package.json` (`package.json` retains `"version": "0.0.0-development"` and `"private": true`). Instead, `build.sbt` computes `ThisBuild / version` dynamically:

```scala
ThisBuild / version := sys.env.getOrElse("RELEASE_VERSION", dvcsFallbackVersion())
```

* **Official CI Releases:** `scripts/build-release.sh` injects `RELEASE_VERSION="${nextRelease.version}"` computed by `semantic-release`, ensuring that the JAR filename, compiled metadata, and GitHub Release tag match identically.
* **Local and Pull Request Builds (`dvcsFallbackVersion()`):** When `RELEASE_VERSION` is unset, `build.sbt` queries Git via `git describe --tags --long --abbrev=7` and derives a valid SemVer-compatible string:
  * **Exact tag (`count == 0`):** Returns `<tag>` directly (stripping any leading `v`).
  * **Commits ahead of a stable tag:** Returns `<tag>-<count>+<hash>` (e.g., `1.0.0-3+a1b2c3d`).
  * **Commits ahead of a hyphenated pre-release tag:** Appends `.<count>+<hash>` (e.g., `1.0.0-beta.1.3+a1b2c3d`) so the result remains valid SemVer without introducing a second hyphen.
  * **Untagged repository:** Falls back to `0.1.0-<YYYYMMDDTHHMMSS>` derived from the latest commit timestamp (`git log -n1`), or `0.1.0-local` if Git metadata is unavailable.

This guarantees that every local or PR artifact is uniquely traceable to the exact DVCS commit that produced it.

---

## 3.6 Automated Release Pipeline Architecture

Automated releases are orchestrated by `.github/workflows/release.yml`, `release.config.js`, and `scripts/build-release.sh`:

1. **Strict Trigger Isolation & Security:**
   * `release.yml` runs **exclusively on `push`** to `[main, develop]`—never on `pull_request`—isolating write permissions (`contents: write`, `issues: write`, `pull-requests: write`) and `GITHUB_TOKEN` from untrusted or fork PRs.
2. **Pre-Release Verification Gate (`verify.yml`):**
   * Before computing a version, `release.yml` invokes the shared reusable workflow `./.github/workflows/verify.yml` (`full-matrix: false`), running `sbt fmtCheck lint dependencyLockCheck` and `sbt test` (JVM + Scala.js via `jsdom`) under least-privilege `contents: read`.
3. **Full History Checkout & Environment Setup:**
   * The `release` job (`needs: verify`) checks out the repository with `fetch-depth: 0` (required by `semantic-release` to traverse all tags and commits) and `persist-credentials: false` (ensuring Git push authenticates strictly via `GITHUB_TOKEN`), then sets up JDK 21, `sbt`, Coursier's Google Maven mirror, Node 22 (`npm ci`), and system packages (`zip`, `pandoc`, `texlive-latex-recommended`).
4. **Plugin Execution Chain (`release.config.js`):**
   * `@semantic-release/commit-analyzer`: Determines whether a release is warranted and computes the next SemVer version.
   * `@semantic-release/release-notes-generator`: Generates structured release notes grouped by commit type.
   * `@semantic-release/exec`: Invokes `./scripts/build-release.sh ${nextRelease.version}` to build all versioned deliverables into `dist/`:
     * **JVM Executable Fat JAR:** `dist/mini-balatro-<version>.jar` (via `sbt jvmApp/assembly`).
     * **Scala.js Web Bundle:** `dist/mini-balatro-js-<version>.zip` (combining `jsApp/fullLinkJS` output with `web/index.html` so the archive is directly runnable).
     * **Project Report PDF:** `dist/mini-balatro-report-<version>.pdf` (compiled from `docs/report/0*.md` via `pandoc` and LaTeX).
   * `@semantic-release/github`: Creates the annotated Git tag, publishes the GitHub Release with generated notes, and attaches all three versioned artifacts.