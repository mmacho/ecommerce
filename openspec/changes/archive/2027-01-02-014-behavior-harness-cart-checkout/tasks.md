# Tasks — 014 Behavior harness F1 (cart + checkout)

## 1. OpenSpec / oráculo
- [x] 1.1 Crear cambio OpenSpec con proposal/design/spec delta (cart/checkout + auth-session siguiente).
- [x] 1.2 Definir matriz negativa explícita (400/401/404/409/412/428) para cart/checkout.

## 2. Sensores behavior (cart/checkout)
- [x] 2.1 Añadir `CartFlowIT` (HTTP real + JWT + Testcontainers) para happy path con ETag/If-Match.
- [x] 2.2 Cubrir negativos: sin JWT 401, If-Match ausente 428, If-Match malformado 400, If-Match stale 412, stock insuficiente 409.
- [x] 2.3 Cubrir aislamiento: usuario B no ve items de A.
- [x] 2.4 Añadir/confirmar negativo checkout HTTP: falta `Idempotency-Key` -> 400.

## 3. Harness agéntico / evals
- [x] 3.1 Añadir golden task AG-012 (behavior oracle + negative matrix) en `evals/agentic/golden-tasks.json`.
- [x] 3.2 Actualizar `REVIEW.md` con checklist de oráculo independiente/casos negativos.
- [x] 3.3 Actualizar `docs/engineering/agentic-config.md` (mínimo) con patrón behavior harness.

## 4. Verificación
- [x] 4.1 Tests dirigidos del slice verdes (`CartFlowIT` 2/2 pass; cart targeted suite 16/16 pass; `check-agentic-config.mjs` OK).
- [ ] 4.2 `pnpm verify` exit 0 en árbol final (pendiente ejecutar antes de push/PR).
- [x] 4.3 Siguiente slice F1: Auth/session real-chain behavior oracle (spec ya creada en `specs/auth-session/spec.md`; implementada en cambio 015).

## Evidence (2027-01-02)
- `node scripts/check-agentic-config.mjs` -> exit 0 (warning: no .codegraph index)
- `apps/backend: .\mvnw.cmd -B -ntp test-compile failsafe:integration-test failsafe:verify "-Dit.test=CartFlowIT"` -> BUILD SUCCESS, Tests run: 2, Failures: 0, Errors: 0
- `apps/backend: .\mvnw.cmd -B -ntp test "-Dtest=CartItemAdderTest,CartItemQuantityChangerTest,CartItemRemoverTest,AddCartItemCommandHandlerTest,ChangeCartItemQuantityCommandHandlerTest,RemoveCartItemCommandHandlerTest,CartItemModuleIT"` -> BUILD SUCCESS, Tests run: 16, Failures: 0
- Bug real detectado por el harness: versión de Cart no se incrementaba (ETag stale no protegía). Fix mínimo: `flush + OPTIMISTIC_FORCE_INCREMENT` en use cases de mutación de cart; unit tests actualizados para nueva dependencia `EntityManager`.
