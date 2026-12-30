---
name: backend-maven-quality-gate
description: Maintain the backend Maven quality gate in this repo. Use when changing pom.xml, Surefire/Failsafe/JaCoCo/SpotBugs/PMD/Checkstyle/Spotless/ErrorProne, or debugging verify/CI failures.
---

# Maven Quality Gate (ShopStack)

## Source of truth (do not assume coverage)

| Context | Real command | What it guarantees |
| --- | --- | --- |
| Canonical local gate | `pnpm verify` (root) | Backend (`test-compile spotless:check checkstyle:check verify`) + frontend + OpenAPI drift (`scripts/verify-all.mjs`) |
| Backend-only (local equivalent) | `cd apps/backend && .\mvnw.cmd -B -ntp test-compile spotless:check checkstyle:check verify` | Compile + explicit POM format/Checkstyle + `verify` lifecycle |
| Backend CI (`.github/workflows/ci-backend.yml`) | `./mvnw -B -ntp test-compile spotless:check checkstyle:check verify` | Same backend gate as local (includes explicit checks not bound to lifecycle) |

**Rule:** if a gate must run in CI, bind it to a lifecycle phase or invoke it explicitly in the workflow. Keep workflow, `scripts/verify-all.mjs`, and this skill aligned.

## Lifecycle / binding (key)

- **Bound to lifecycle (runs in `mvn verify`):** Enforcer, Spring Java Format (`validate`), maven-dependency-plugin (`properties`, required for `${org.mockito:mockito-core:jar}`), Surefire (`test`), Failsafe (`integration-test`/`verify`), JaCoCo (prepare-agent/report/check), SpotBugs+FindSecBugs (`verify`), PMD + CPD (`verify`), build-info/repackage (Spring Boot).
- **Configured but NOT bound (explicit only):** `spotless:check` (POM sort), `checkstyle:check` (correctness rules; Java style is governed by Spring Java Format). This is why `pnpm verify` calls them before `verify`.
- **Compilation (hidden gate):** `maven-compiler-plugin` with ErrorProne + NullAway. Main: `NullAway:ERROR` (JSpecify mode, package `com.shopstack`). Test compile: `NullAway:WARN`. Do not weaken.

## Gates and real wiring

- **Enforcer:** Java `>=25`, Maven `>=3.9.0`, `requireNoRepositories`, `banDuplicatePomDependencyVersions`.
- **Format:** Spring Java Format `validate` in `validate` (Java). Spotless only for POM (`sortPom`) - explicit.
- **Checkstyle:** `config/checkstyle/checkstyle.xml` (correctness: imports, equals/hashCode, etc.; not style). Explicit.
- **Surefire:** unit tests; excludes `**/*IT.java`, `**/*ITCase.java`; `argLine`: `@{argLine} -javaagent:${org.mockito:mockito-core:jar} -Xshare:off` (requires `dependency:properties`).
- **Failsafe:** includes `**/*IT.java`, `**/*ITCase.java`; same `argLine`; `integration-test` + `verify`.
- **JaCoCo:** `prepare-agent` + `report` + `check` in `verify`; BUNDLE `LINE COVEREDRATIO >= 0.82`. Keep `@{argLine}` in Surefire/Failsafe or coverage breaks. Current justified exclusions: `**/*Application.class`, `**/*Config.class`, `**/DemoDataSeeder.class`, `**/*_.class` (generated JPA metamodel).
- **SpotBugs + FindSecBugs:** `Max`/`Medium`, `failOnError=true`, `verify`; exclude `apps/backend/config/spotbugs/exclude.xml` (metamodel `*_`).
- **PMD:** rules in `config/pmd/ruleset.xml`; `failOnViolation=true`. **CPD** also in `verify` (`cpd-check`, `minimumTokens=75`, ignores identifiers/literals, excludes generated-sources).
- **Opt-in profiles (not default gate):** `local-owasp` (dependency-check, CVSS>=7), `local-sbom` (CycloneDX + Trivy), `mutation` (PIT, mutation threshold 70%).

## Debug commands

```bash
# Full local gate
pnpm verify

# Backend only (same as verify-all for backend)
cd apps/backend && .\mvnw.cmd -B -ntp test-compile spotless:check checkstyle:check verify

# Lifecycle only (without non-bound explicit checks: spotless/checkstyle)
cd apps/backend && .\mvnw.cmd -B -ntp verify

# Format
.\mvnw.cmd -ntp spotless:check
.\mvnw.cmd -ntp spotless:apply   # POM only; review diff
.\mvnw.cmd -ntp spring-javaformat:validate

# Static analysis / coverage
.\mvnw.cmd -ntp checkstyle:check
.\mvnw.cmd -ntp spotbugs:check
.\mvnw.cmd -ntp pmd:check pmd:cpd-check
.\mvnw.cmd -ntp test jacoco:report

# Narrow tests
.\mvnw.cmd -ntp -Dtest=MyTest test
.\mvnw.cmd -ntp -Dit.test=MyIT failsafe:integration-test failsafe:verify
```

Reports: `target/site/jacoco/`, `target/surefire-reports/`, `target/failsafe-reports/`, `target/pmd.xml`, `target/cpd.xml`, `target/spotbugsXml.xml`.

## Safe change rules
- Do not weaken rules/thresholds/exclusions to "make it green"; justify and narrow any exclusion.
- Keep `@{argLine}` in Surefire and Failsafe (JaCoCo + Mockito agent).
- When adding a plugin: decide phase/binding; if slow/external, use an opt-in profile.
- If you change the local/CI gate, update `scripts/verify-all.mjs`, workflows, and this skill together.
- Keep Maven wrapper aligned: `scripts/check-maven-wrapper.mjs` (in `pnpm verify`) validates `wrapperVersion`, wrapper scripts, and `distributionUrl` stay consistent; update wrapper scripts + `distributionUrl` together.

## Checklist
- [ ] `pnpm verify` green (or equivalent backend command)
- [ ] lifecycle/bindings consistent with CI (or workflow updated)
- [ ] no weakened rules / exclusions justified
- [ ] `@{argLine}` intact in Surefire/Failsafe

## References (official)
- Maven Surefire: https://maven.apache.org/surefire/maven-surefire-plugin/
- Maven Failsafe: https://maven.apache.org/surefire/maven-failsafe-plugin/
- JaCoCo Maven: https://www.jacoco.org/jacoco/trunk/doc/maven.html
- Spotless: https://github.com/diffplug/spotless
- SpotBugs Maven: https://spotbugs.github.io/spotbugs-maven-plugin/
- PMD Maven: https://maven.apache.org/plugins/maven-pmd-plugin/
- Maven Enforcer: https://maven.apache.org/enforcer/maven-enforcer-plugin/
