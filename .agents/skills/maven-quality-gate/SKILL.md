---
name: maven-quality-gate
description: Maintain the Maven/verify quality gate for this backend. Use when changing pom.xml, CI/build scripts, Surefire/Failsafe/JaCoCo/SpotBugs/PMD/formatting, or when pnpm verify fails in backend steps.
---

# Maven Quality Gate (ShopStack)

## Source of truth
- Local/CI gate: `pnpm verify` (root) / backend `mvn -B -ntp test-compile spotless:check checkstyle:check verify`.

## Key wiring (do not break)
- JaCoCo: prepare-agent + report + check at verify; keep `@{argLine}` in Surefire/Failsafe.
- Surefire: unit tests; Mockito agent via argLine; excludes `*IT`/`*ITCase`.
- Failsafe: `*IT`/`*ITCase` integration-test+verify.
- SpotBugs+FindSecBugs: blocking at verify; exclude generated `*_ .class` metamodel.
- PMD: blocking at verify.
- Formatting: Spring Java Format (validate) + Spotless (POM); Checkstyle correctness rules.

## Troubleshooting
- Coverage false low: check JaCoCo excludes/generated classes.
- Mockito self-attach warning: keep javaagent argLine.
- Generated metamodel noise: exclude `*_.class` / filter, don't weaken rules.
- New plugin: bind to right phase, prefer profile for slow/optional scans.

## Checklist
`[ ] pnpm verify green  [ ] no rule weakened  [ ] exclusions justified`
