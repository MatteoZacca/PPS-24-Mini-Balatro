# Mini-Balatro

A cross-platform Scala 3 roguelike poker deckbuilder inspired by *Balatro*.

## Overview & Scope

*Mini-Balatro* implements a deterministic, pure-functional core running across both **JVM** and **Web Browser (Scala.js)**:

* **Progression:** 2 `Ante` tiers (6 `Blind` encounters total) leading to `Victory` or `GameOver`.
* **Core Mechanics:** 10 `PokerHand` rankings, deterministic 3-phase `Chips × Mult` scoring pipeline, and 12 curated `Joker` cards implemented via a Scala 3 internal DSL (excluding `Planet`, `Tarot`, `Enhancement`, and `Seal` mechanics).
* **Architecture:** Domain-Driven Design split across 4 Bounded Contexts (`Scoring`, `Encounter`, `Economy`, `Progression`) plus a minimal `Shared Kernel`, organized using Hexagonal Architecture (Ports & Adapters).

## Repository Structure

```text
.
├── modules/
│   ├── core/          # Cross-compiled (JVM + JS) domain & application layers
│   ├── jvm-app/       # JVM adapter and executable Fat JAR entry point
│   └── js-app/        # Scala.js browser adapter entry point
├── docs/report/       # Markdown project reports compiled to PDF in CI
│   ├── pps/           # PPS 7-chapter report (Italian)
│   └── spe/           # SPE report
├── scripts/           # Automated release artifact build script
├── build.sbt          # Multi-platform sbt build with dynamic SemVer
└── release.config.js  # semantic-release configuration
```

## Prerequisites

* **JDK:** 17 or 21 (Eclipse Temurin recommended)
* **sbt:** 1.13.x launcher
* **Node.js:** 22 (required for Scala.js test execution and release tooling)
* **Optional (PDF report):** `pandoc` and `texlive-latex-recommended`

## Quick Start

```bash
# Run all JVM and Scala.js unit/integration tests
sbt test

# Check code formatting (Scalafmt) and static analysis (Scalafix)
sbt fmtCheck lint

# Generate JVM test coverage report
sbt coverageJvm

# Build the standalone JVM Fat JAR
sbt jvmApp/assembly
java -jar modules/jvm-app/target/scala-3.10.1/mini-balatro-*.jar

# Build the optimized Scala.js bundle
sbt jsApp/fullLinkJS
```

## Public API & Versioning

This project follows **Semantic Versioning 2.0.0** (`X.Y.Z[-P][+B]`) with a strict **no-retract** policy and automated versioning powered by `semantic-release` and **Conventional Commits**:

* **Pre-releases (`develop`):** Active sprint integrations publish automated beta pre-releases (`1.0.0-beta.N`) attaching the versioned JVM Fat JAR, Scala.js bundle, and PPS/SPE PDF reports.
* **Stable releases (`main`):** Promoted once the declared Public API stabilizes (`1.0.0` onward).
* **Local / PR builds:** `build.sbt` derives a SemVer-compatible version automatically from Git history (`git describe`), or accepts an explicit `RELEASE_VERSION` override during official releases.

For Semantic Versioning purposes, *Mini-Balatro*'s declared **Public API** consists of:

1. The CLI flags and interactive command grammar.
2. The persisted JSON save-file schema (`RunSnapshotDto`, versioned via `schemaVersion`).
3. The public `core` library interfaces and Published Language types.

## Contributing & Governance

* **Workflow, branching, and Conventional Commits:** See [CONTRIBUTING.md](CONTRIBUTING.md).
* **AI agent rules and disclosures:** See `AGENTS.md` and `AI-DECLARATION.md` *(once added)*.
* **License:** Licensed under the [GNU General Public License v3.0](LICENSE) (`GPL-3.0-only`).