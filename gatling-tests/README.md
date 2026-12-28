# Gatling load tests (optional)

Optional load/performance smoke tests for ShopStack. **Not part of `pnpm verify` / CI gate.**

## Prerequisites
- Backend running locally with demo data:
  - `docker compose -f infra/docker-compose.yml up -d`
  - `cd apps/backend && ./mvnw.cmd spring-boot:run -D"spring-boot.run.profiles=local"` (Windows)
  - `cd apps/backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local` (macOS/Linux)
- App reachable at `http://localhost:8080` (or pass `-DbaseUrl=...`)

## Run
```bash
cd gatling-tests
mvn gatling:test
```

Specific simulation:
```bash
mvn gatling:test -Dgatling.simulationClass=com.shopstack.perf.CatalogBrowseSimulation
```

Tunable properties:
- `baseUrl` (default `http://localhost:8080`)
- `users` (default `10`)
- `rampSeconds` (default `10`)

Reports: `gatling-tests/target/gatling/`.

## Notes
- Example covers catalog browse flow: login -> list products -> product detail.
- Uses demo credentials from `src/test/resources/data/users.csv`.
- Keep scenarios realistic and idempotent; do not point at production without approval.
- Accepted standard for load smoke before major releases; not a required PR gate.
