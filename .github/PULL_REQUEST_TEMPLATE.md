## Summary

<!-- Briefly explain what this PR changes and why. -->

## Linked Issue

Closes #<!-- issue number -->

## Type of Change

- [ ] `feat`: New user-facing feature or domain capability
- [ ] `fix`: Bug fix in production code
- [ ] `perf`: Performance improvement
- [ ] `docs`: Documentation, Scaladoc, or report chapters
- [ ] `refactor`: Internal restructuring without behavior changes
- [ ] `test`: Adding or updating tests
- [ ] `build` / `ci` / `chore`: Build system, workflows, or repository maintenance
- [ ] `BREAKING CHANGE`: Incompatible change to the declared Public API

## Affected Areas

- [ ] `modules/core/shared` (pure domain / application logic)
- [ ] `modules/jvm-app` (JVM CLI / Fat JAR)
- [ ] `modules/js-app` (Scala.js / Laminar UI)
- [ ] `docs/report` / repository documentation
- [ ] `.github` / `build.sbt` / tooling

## Definition of Done Checklist

- [ ] PR title follows Conventional Commits (`<type>(<scope>): <description>`)
- [ ] Installed JS test dependencies if `package-lock.json` changed (`npm ci`)
- [ ] Applied GPLv3 headers and formatting (`sbt headerCreate scalafmtAll scalafmtSbt`)
- [ ] Regenerated lockfiles if sbt dependencies changed (`sbt dependencyLockWrite`)
- [ ] Verified local quality gates (`sbt fmtCheck lint dependencyLockCheck test`)
- [ ] Kept `modules/core/shared` platform-agnostic and Bounded Context boundaries intact
- [ ] Added or updated Scaladoc on new/changed public types and updated relevant docs/report sections