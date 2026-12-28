---
name: qa-load-gatling
description: Create or run optional Gatling load/performance smoke tests for ShopStack. Use when adding a load scenario, tuning users/ramp/assertions, or validating catalog/checkout performance locally before a release. Not a CI/verify gate.
---

# QA Load (Gatling, optional) — 10/10 baseline

## Official references (source of truth)
- Gatling docs: https://docs.gatling.io/
- Java DSL/core concepts: https://docs.gatling.io/concepts/
- HTTP scripting: https://docs.gatling.io/reference/script/http/
- Injection/workload model: https://docs.gatling.io/concepts/injection/
- Assertions: https://docs.gatling.io/concepts/assertions/
- Maven plugin: https://docs.gatling.io/integrations/build-tools/maven-plugin/
- Gatling AI skills/extensions: https://docs.gatling.io/ai/plugins/skills/ and https://github.com/gatling/gatling-ai-extensions
- Gatling MCP server (ecosystem, Enterprise/AI workflows): https://docs.gatling.io/ai/plugins/mcp-server/

## MCP / agentic config
- **No Gatling MCP configured in this repo.** Not required for local OSS Gatling smoke tests.
- Gatling offers AI/MCP ecosystem components (mainly Enterprise/AI workflows); only add if there is a real use case and credentials/setup are controlled.
- Use official Gatling skills (`gatling-bootstrap-project`, `gatling-detect-existing-project`, `gatling-build-tools`, config-as-code/converters) as external baseline when appropriate; this skill is the **repo delta**.

## Repo state
- Optional module: `gatling-tests/` (separate Maven module, Java 25, Gatling Java DSL).
- Example: `com.shopstack.perf.CatalogBrowseSimulation` (login -> browse -> detail -> authenticated cart).
- **Not** part of `pnpm verify` and not a required PR gate.

## Run (local)
Prereq: backend running with local profile + seeded data.
```bash
cd gatling-tests && mvn gatling:test
mvn gatling:test -Dgatling.simulationClass=com.shopstack.perf.CatalogBrowseSimulation
mvn gatling:test -DbaseUrl=http://localhost:8080
```

## Scenario design (best practices)
- Model a realistic business journey (think time/pauses, feeders, correlations).
- Start as smoke/load sanity (small ramp), then grow to baseline/stress/soak only with explicit goal.
- Use feeders/CSV for credentials/test data (`src/test/resources/data/*.csv`); never hardcode secrets.
- Keep runs idempotent and safe; never target production without explicit approval and scope.
- Prefer read-heavy smoke first. Write flows must use isolated data, idempotency keys, and cleanup awareness.
- Correlate dynamic values (tokens/IDs) with checks; fail fast on missing data.
- Assertions: start with global success/failure rate and p95/p99 latency; tighten against known baseline.
- Avoid unrealistic hammering (no think time, huge users) unless intentionally stress-testing.

## Review checklist
[ ] realistic flow  [ ] no secrets  [ ] feeders/correlation  [ ] pauses/think time  [ ] safe target  [ ] assertions  [ ] reproducible command  [ ] report reviewed  [ ] not wired into required verify gate
