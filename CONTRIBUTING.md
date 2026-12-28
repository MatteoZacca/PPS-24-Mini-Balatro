# Contributing to Mini-Balatro

This document defines the branching model, commit conventions, code quality gates, and automated release workflow used across the repository.

---

## 1. Branching Strategy

The repository follows a simplified Gitflow model with two protected long-lived branches and short-lived task branches:

| Branch | Purpose | Protection & Release Behavior |
| :--- | :--- | :--- |
| `main` | Stable, release-ready codebase | Protected (PR + 1 approval + required CI checks). Publishes stable SemVer releases (`1.0.0`, `1.1.0`, `1.1.1`, ...) via `semantic-release`. |
| `develop` | Continuous sprint integration | Protected (PR + 1 approval + required CI checks). Publishes beta pre-releases (`1.0.0-beta.N`, ...) via `semantic-release`. |
| `<type>/<short-name>` | Short-lived task branch cut from `develop` | Deleted automatically after merging into `develop`. Examples: `feat/poker-hand-scoring`, `fix/discard-budget`, `docs/chapter-3`. |

### Standard Task Workflow

1. Branch off the latest `develop`:
   ```bash
   git checkout develop
   git pull origin develop
   git checkout -b feat/your-task-name
   ```
2. Keep commits small, atomic, and formatted according to Conventional Commits (Section 2).
3. Run the local quality suite before pushing (Section 4).
4. Open a Pull Request targeting **`develop`**, linked to the corresponding GitHub Issue / Project card, with a Conventional Commit PR title.
5. Once all required CI checks pass and at least **1 teammate approves**, merge into `develop` using **Squash and merge** *(or **Rebase and merge** if every commit on the branch is already an atomic Conventional Commit)*.

### Promoting `develop` to `main` (Stable Releases)

* Open a Pull Request from **`develop` $\rightarrow$ `main`** only when the milestone is release-ready (first promotion at `v1.0.0` once the declared Public API is stable).
* **Always use `Create a merge commit`** (never Squash and merge between two long-lived branches) so Git history stays aligned and `semantic-release` can read every Conventional Commit in the release.
* Immediately after a stable release is tagged on `main`, open a quick sync PR from **`main` $\rightarrow$ `develop`** (using **Create a merge commit**) so `develop` inherits the new stable tag for subsequent pre-releases.

---

## 2. Commit Message Convention (Conventional Commits)

All commits merged into `develop` and `main` (and all PR titles targeting `develop`) must follow the [Conventional Commits](https://www.conventionalcommits.org/) specification:

```text
<type>[(<scope>)][!]: <short imperative description>

[optional body]

[optional BREAKING CHANGE: <description>]
```

### Commit Types & SemVer Impact

| Type | Description | Example | SemVer Bump |
| :--- | :--- | :--- | :---: |
| `feat` | Adds a new user-facing feature or domain capability | `feat(scoring): implement 3-phase Chips x Mult pipeline` | `MINOR` |
| `fix` | Fixes a bug in production code | `fix(encounter): block discard when budget is zero` | `PATCH` |
| `perf` | Improves runtime performance without changing behavior | `perf(scoring): optimize straight flush detection` | `PATCH` |
| `docs` | Adds or updates documentation, Scaladoc, or report chapters | `docs(report): complete context map in chapter 3` | `PATCH` |
| `refactor` | Restructures code without adding features or fixing bugs | `refactor(economy): extract ShopFactory from service` | None |
| `test` | Adds or updates automated tests without touching production code | `test(scoring): add ScalaCheck hand ranking properties` | None |
| `style` | Applies pure formatting/whitespace changes (`scalafmt`) | `style(shared): apply scalafmt to value objects` | None |
| `build` | Changes build files, dependencies, or packaging (`build.sbt`, plugins) | `build(version): derive dynamic SemVer from git describe` | None |
| `ci` | Changes GitHub Actions workflows or release scripts | `ci(release): enable beta pre-releases on develop` | None |
| `chore` | Routine maintenance or sprint process tracking (`process/`) | `chore(process): log sprint-2 review notes` | None |

* **Breaking Changes (`MAJOR`):** Append `!` immediately before `:` (e.g., `feat!(storage): migrate save schema to v2`) and/or include a `BREAKING CHANGE:` footer explaining the incompatibility against the declared Public API.
* **Recommended Scopes:** `scoring`, `encounter`, `economy`, `progression`, `shared`, `jvm`, `js`, `e2e`, `ci`, `report`, `process`, `readme`, `deps`, `release`, `version`.

---

## 3. Automated Versioning & Release Policy

* **Never hardcode version numbers** in `build.sbt` or manually create GitHub Releases.
* `semantic-release` automatically computes versions from Conventional Commits, creates Git tags, writes release notes, runs `scripts/build-release.sh`, and uploads the versioned Fat JAR, Scala.js ZIP, and PPS/SPE PDF reports to GitHub Releases.
* **No-Retract Policy:** Never edit, overwrite, or delete a published release or tag. If a defect or typo is found in a published release, merge a `fix:` or `docs:` commit to publish the next patch version.

---

## 4. Local Quality & Architectural Checklist

Before opening a Pull Request, run all local checks—these match the mandatory CI gates in `.github/workflows/ci.yml`:

```bash
# One-time (or after package-lock.json changes): install jsdom for Scala.js DOM tests
npm ci

# Attach GPLv3 license headers to new files and auto-format Scala sources and build.sbt
sbt headerCreate scalafmtAll scalafmtSbt

# Verify formatting, headers, Scalafix rules, dependency lockfiles, and cross-platform tests
sbt fmtCheck lint dependencyLockCheck test

# After updating sbt dependencies (including on Renovate PRs): regenerate build.sbt.lock files
sbt dependencyLockWrite

# Optional: verify JVM coverage and Fat JAR assembly
sbt coverageJvm
sbt jvmApp/assembly
```

### Code & Architecture Standards

* **Idiomatic Scala 3:** No `var`, `null`, `return`, or `while` loops (enforced by `.scalafix.conf`), and zero compiler warnings (`-Werror`, `-Wunused:all`). Prefer `opaque type`, closed `enum` ADTs, immutable collections, and `Either` for domain errors.
* **Cross-Platform Core:** Code inside `modules/core/shared/` must remain pure and platform-agnostic (no JVM file I/O or browser DOM APIs).
* **Bounded Context Isolation:** Keep `Encounter` and `Economy` decoupled (*Separate Ways*); cross-context communication flows through `Shared Kernel`, `Published Language`, or `Progression`.
* **Self-Contained Tests:** All unit and integration tests must run in parallel locally via `sbt test` without relying on external CI services or shared mutable state.

---

## 5. Pull Request Review Requirements

Every Pull Request targeting `develop` or `main` must pass:

1. **Automated CI Checks:** `Format and lint` (formatting, GPLv3 license headers, Scalafix rules, and `dependencyLockCheck`), `Test` across Ubuntu/Windows and JDK 17/21 (including `npm ci` for `jsdom` and Fat JAR assembly on JDK 21), `Coverage`, and (on `develop`) `Conventional PR title`.
2. **Peer Review:** At least 1 approval verifying domain alignment, Scala 3 idiomaticity, architectural boundaries, test coverage, and Scaladoc on public types.