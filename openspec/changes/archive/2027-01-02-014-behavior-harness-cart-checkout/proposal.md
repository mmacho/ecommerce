# 014 — Behavior harness F1 (cart + checkout, luego auth)

## Why

ShopStack ya tiene un harness determinista sólido (`pnpm verify`, Modulith/ArchUnit, tests, OpenAPI drift), pero el *behavior harness* de flujos críticos depende de cobertura dispersa y no siempre explicita el oráculo independiente (qué debe cumplirse, con qué matriz negativa, en qué capa). Siguiendo Fowler/Jain: aumentar confianza agéntica con **oráculos independientes + sensores ejecutables** (atención ejecutable), no con más prompt.

## What Changes

- Crear harness de comportamiento F1 para **Cart + Checkout** (primero), con **Auth/sesión** como siguiente flujo F1.
- Definir oráculos independientes por flujo (escenarios OpenSpec + matriz negativa + ejemplos de contrato) antes de/de forma trazable con la implementación.
- Añadir sensores automatizados de cadena real HTTP+seguridad+persistencia para cart/checkout (casos felices y negativos).
- Ajustar config agéntica/harness/evals para que el patrón sea repetible (golden task, checklist de review, guía).

## Scope (F1)

Incluye:
- Cart: lectura autenticada, mutaciones versionadas (`If-Match`/ETag), aislamiento por usuario, errores de contrato (`400/401/404/409/412/428`).
- Checkout/orders: creación con `Idempotency-Key`, rechazo por falta de clave / conflicto de clave ajena, flujo feliz existente preservado.
- Agentic harness: actualización de `evals/agentic/golden-tasks.json`, `REVIEW.md`, `docs/engineering/agentic-config.md` (mínimo, sin duplicar).

Excluye (follow-up F1b/F2):
- Refactor funcional de cart/checkout.
- Auth/sesión (se especifica como siguiente, no se implementa en este slice salvo preparación).
- Gatling nightly/CI nuevo (F2).

## Impact

- `openspec/changes/2027-01-02-014-behavior-harness-cart-checkout/*`
- `apps/backend/src/test/java/com/shopstack/cart/*IT` (nuevo/ajustado)
- `apps/backend/src/test/java/com/shopstack/orders/*IT` (ajuste mínimo si falta negativo HTTP)
- `evals/agentic/golden-tasks.json`, `REVIEW.md`, `docs/engineering/agentic-config.md`

## Risks / notes

- Riesgo bajo: cambios principalmente de spec/tests/docs. No cambia contrato runtime salvo que un test revele bug (en ese caso: fix mínimo + test).
- Regla: no debilitar gates ni relajar aserciones para “hacer pasar”.
