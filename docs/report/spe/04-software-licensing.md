# 4. Software Licensing and Compliance Automation

## 4.1 Why a Proven Open-Source License Is Required

A software license is the legal instrument that regulates access, use, modification, and redistribution of software. Without an explicit license, two critical risks arise:

1. **Unlicensed software is legally unusable:** Software distributed without a license remains under full default copyright protection. Third parties—including evaluators, contributors, or downstream users—have no legal permission to copy, modify, or redistribute it. Waiting for copyright expiration to enter the public domain is impractical (exceeding 100 years for software released after 2008).
2. **Custom licenses introduce legal conflicts:** Copyright law varies significantly across national jurisdictions. Writing a bespoke license without legal counsel risks creating unenforceable clauses or conflicting with local legislation (such as European Union copyright law).

Accordingly, Mini-Balatro adopts a well-established, internationally vetted Free and Open Source Software (FOSS) license rather than leaving the repository unlicensed or drafting custom terms.

## 4.2 Chosen License: GNU GPLv3 (`GPL-3.0-only`)

Mini-Balatro is licensed under the **GNU General Public License v3.0 (`GPL-3.0-only`)**, a **strong copyleft**, Free and Open Source license.

### Rationale

* **Preservation of Freedoms:** Because GPLv3 enforces strong copyleft, any modified version or derivative work redistributed by third parties must also be released under a GPLv3-compatible license with its source code available. This guarantees that Mini-Balatro and any extensions built upon it remain free and open source throughout their lifecycle.
* **Explicit Scope (`GPL-3.0-only`):** The team explicitly selected `GPL-3.0-only` rather than `GPL-3.0-or-later` to bind the codebase strictly to the known legal terms of version 3, avoiding automatic inheritance of unreviewed future license revisions.
* **Non-Code Assets:** Because GPLv3 is designed specifically for software source code, separate documentation artifacts, diagrams, or media assets may be licensed under a **Creative Commons** license (e.g., `CC-BY-4.0` or `CC-BY-SA-4.0`) if distributed independently.

## 4.3 Dependency Compatibility and Distribution Implications

Adopting a strong copyleft license requires ongoing discipline regarding third-party dependencies, binary releases, and intellectual property:

* **Ecosystem Dependency Compatibility:** Mini-Balatro's toolchain and runtime dependencies—`Scala 3`, `Scala.js`, `MUnit`, `uPickle`, and `Laminar`—are distributed under permissive licenses (Apache 2.0, MIT, or BSD), all of which are compatible with GNU GPLv3 (notably, Apache 2.0 is compatible with GPLv3, unlike GPLv2). The team enforces a policy against introducing GPLv3-incompatible runtime dependencies (such as GPLv2-only without "or later" or proprietary SDKs).
* **Binary Distribution & Source Availability:** When distributing compiled binaries through GitHub Releases—specifically the JVM executable Fat JAR (`mini-balatro-<version>.jar`) and the Scala.js web bundle (`mini-balatro-js-<version>.zip`)—GPLv3 requires accompanying them with the license and making the corresponding source code available. Publishing releases directly on the public GitHub repository alongside annotated Git tags satisfies source availability cleanly; when bundling Apache-2.0 dependencies into the Fat JAR via `sbt-assembly`, third-party `LICENSE` and `NOTICE` files must be preserved.
* **Third-Party Intellectual Property:** Although Mini-Balatro's gameplay mechanics are inspired by the commercial game *Balatro*, the repository strictly excludes all copyrighted artwork, audio, and trademarks from the original title, ensuring that only original or properly licensed assets are ever distributed.

## 4.4 Technical Application and Automated Compliance in CI

* The repository root contains a plain-text `LICENSE` file holding the **verbatim, unmodified official text** of the GNU General Public License v3.0 (downloaded directly from `https://www.gnu.org/licenses/gpl-3.0.txt`). In accordance with GPLv3 rules, the body of the license text itself is never edited; author names and copyright years are placed in the source file headers instead.
* `README.md` explicitly declares and links to `[GNU General Public License v3.0](LICENSE) (GPL-3.0-only)`.

Mini-Balatro automates license headers directly inside the `sbt` build system:

* **Plugin:** `com.github.sbt:sbt-header` (`5.11.0`) is declared in `project/plugins.sbt`.
* **Canonical Header Template:** `build.sbt` defines `ThisBuild / headerLicense` using `HeaderLicense.Custom(...)` with the official GPLv3 notice naming all copyright holders (`Matteo Zaccarini, Yosberto Baro, Eleonora Falconi`) and year (`2026`).
* **Developer Command:** The `build.sbt` alias `headerCreate` (`headerCreateAll`) attaches or updates the GPLv3 header across all Scala sources (`Compile` and `Test` scopes across `core`, `jvm-app`, and `js-app`). This command is documented in `CONTRIBUTING.md` and in the Pull Request DoD checklist (`.github/PULL_REQUEST_TEMPLATE.md`).

Header compliance is enforced automatically as a mandatory quality gate:

* The `fmtCheck` alias in `build.sbt` combines formatting and license verification:
  ```scala
  addCommandAlias("fmtCheck", "scalafmtCheckAll; scalafmtSbtCheck; headerCheckAll")
  ```
* `sbt fmtCheck lint dependencyLockCheck` runs inside the shared reusable workflow `.github/workflows/verify.yml`, which is invoked on every Pull Request by `.github/workflows/ci.yml` and before every release by `.github/workflows/release.yml`. Any newly added Scala file missing the canonical GPLv3 header immediately fails the build.

To ensure machine-readable consistency across JVM and Node.js tooling, the SPDX identifier `GPL-3.0-only` is declared uniformly in:

* **`build.sbt`:** `ThisBuild / licenses := Seq("GPL-3.0-only" -> url("https://www.gnu.org/licenses/gpl-3.0.en.html"))`
* **`package.json`:** `"license": "GPL-3.0-only"` (replacing the default `ISC` placeholder)