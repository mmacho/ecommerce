# Design — 014 Behavior harness F1 (cart + checkout)

## Context

- Backend: Spring Boot 4 / Spring Modulith, JWT stateless, PostgreSQL + Flyway, Testcontainers.
- Cart endpoints (`/api/cart/**`) son autenticados; mutaciones versionadas usan `If-Match` y exponen `ETag`.
- Checkout (`POST /api/orders`) requiere `Idempotency-Key` y crea pedido + reserva + pago.
- Cobertura existente: `CartItemModuleIT` (handlers), WebMvc tests de cart, `OrdersFlowIT` (saga HTTP), `OrderPlacementModuleIT`.

## Problem

Faltan sensores de cadena real HTTP para cart (auth + ETag/precondiciones + aislamiento) y falta empaquetar la matriz negativa como oráculo explícito. Esto reduce la confianza agéntica: el agente puede pasar tests parciales y romper contrato de comportamiento.

## Decision

### 1) Oráculos independientes (guía)
- Fuente de verdad del comportamiento: este OpenSpec + specs existentes (`openspec/specs/cart`, `checkout`, `orders`) + OpenAPI.
- La matriz negativa se expresa como escenarios Given/When/Then y se implementa como tests `*IT` deterministas.
- Cualquier cambio de expectativa requiere actualizar spec y justificar en PR (no “ajustar test” silenciosamente).

### 2) Sensores (feedback) — pirámide

| Capa | Sensor | Propósito |
|---|---|---|
| Web slice | WebMvc existentes | Mapeo HTTP/validación/ProblemDetail rápido |
| Módulo | `*ModuleIT` existentes | Reglas de aplicación/dominio con DB real |
| **Cadena real (nuevo F1)** | `CartFlowIT` (`BaseIT`, `@SpringBootTest` RANDOM_PORT, Testcontainers) | Oráculo E2E-API: JWT real + HTTP + seguridad + persistencia + ETag/If-Match |
| Flujo negocio | `OrdersFlowIT` (existente) | Saga checkout/pago/eventos |
| UI E2E | Playwright existente (opt-in) | Smoke usuario; F2 puede programarlo en CI |

### 3) Matriz negativa F1 (cart/checkout)

Cart:
- Sin JWT -> 401.
- Mutación sin `If-Match` -> 428.
- `If-Match` malformado -> 400.
- `If-Match` stale -> 412.
- Cantidad > stock -> 409.
- Usuario B no ve/modifica carrito de A (aislamiento por identidad JWT; recurso no ajeno direccionable => sin leak).

Checkout:
- Sin `Idempotency-Key` -> 400 (ya cubierto por flujo/contrato; añadir aserción explícita si falta).
- Misma key, otro usuario -> 409 (ya cubierto en module IT; mantener).

Auth/session (F1 siguiente, solo especificado):
- Login inválido/refresh inválido/endpoint protegido sin token -> 401.
- Flujo real con filtro completo + DB read-only (sin mutación de entidad versionada por request).

### 4) Harness agéntico

- Añadir golden task AG-012: “critical-flow behavior oracle + negative matrix”.
- `REVIEW.md`: checklist explícito de oráculo independiente y casos negativos.
- `docs/engineering/agentic-config.md`: referencia mínima al patrón (sin duplicar AGENTS).

## Non-goals

- No añadir frameworks nuevos de contract testing.
- No convertir E2E en gate bloqueante de `pnpm verify` (ya es opt-in por diseño actual).
- No tocar lógica de negocio salvo bug demostrado por test rojo.

## Verification

- Targeted: `cd apps/backend && ./mvnw.cmd -B -ntp test -Dtest=CartFlowIT` (o failsafe/verify según naming) + tests tocados.
- Full gate antes de push/PR: `pnpm verify` (exit 0).
