# Cambio 001 · MVP e-commerce modular

## Por qué

El estudiante necesita un sistema realista pero acotado donde practicar: límites de módulos,
eventos de dominio, consistencia transaccional, contrato OpenAPI, Angular moderno y pruebas
end-to-end. Un monorepo único permite ver todo el ciclo sin repartirlo en repos desconectados.

Este cambio crea el MVP funcional completo y el arnés de verificación que lo protege.

## Qué cambia

- Backend Spring Boot 4 / Spring Modulith 2 con 6 módulos de negocio + `shared`.
- Persistencia PostgreSQL con Flyway, Specifications tipadas y bloqueo optimista.
- Outbox del Event Publication Registry para `OrderCreatedEvent`, `PaymentSucceededEvent` y
  `PaymentFailedEvent`.
- Seguridad JWT con roles `USER` / `ADMIN`, `ProblemDetail` (RFC 9457), correlation id y rate
  limiting básico.
- Frontend Angular 22 standalone con Signals, OnPush, `httpResource` y Signal Forms; cliente
  tipado generado desde `openapi.json`.
- Suite Playwright con POM que cubre catálogo, carrito, pago aprobado, pago rechazado y estados de
  error.
- Harness SDD: OpenSpec, ADRs, Skills portables, agentes (`AGENTS.md`, `opencode.json`,
  `.codex/config.toml`) y CI de GitHub Actions.

## Capacidades afectadas

Todas nuevas:

| Capacidad | Spec |
| --- | --- |
| Catálogo | `specs/catalog/spec.md` |
| Carrito | `specs/cart/spec.md` |
| Pedidos / checkout | `specs/checkout/spec.md` |
| Pagos | `specs/payments/spec.md` |
| Notificaciones | `specs/notifications/spec.md` |
| Identidad | `specs/identity/spec.md` |
| Plataforma / arnés | `specs/platform/spec.md` |

## Impacto

- **Backend**: 7 paquetes de módulo, ~50 clases, 3 migraciones Flyway.
- **Base de datos**: `users`, `products`, `categories`, `carts`, `cart_items`, `orders`,
  `order_items`, `payment_intents`, `notifications`, `event_publication`.
- **Contrato**: `apps/backend/openapi.json` → `apps/frontend/src/app/core/api/schema.d.ts`.
- **Frontend**: rutas `/catalog`, `/cart`, `/checkout`, `/notifications`, `/login`.
- **E2E**: 9 escenarios Playwright.
- **CI**: 3 workflows (backend, frontend, e2e).

## Fuera de alcance (deliberadamente)

- Pasarela de pago real (Stripe/Adyen): el módulo implementa el puerto y un sandbox determinista.
- Refresh tokens, verificación de email, recuperación de contraseña.
- Microservicios, Kafka, Kubernetes: el objetivo es un monolito modular bien entendido.
- Panel de administración completo (solo endpoints de producto protegidos por `ADMIN`).
- Múltiples monedas e impuestos.

## Riesgos y mitigación

| Riesgo | Mitigación |
| --- | --- |
| Sobreventa por concurrencia | `@Version` + test concurrente que exige exactamente un 201 |
| Evento perdido tras un crash | Outbox JPA `event_publication` + listeners idempotentes |
| Deriva del contrato | `scripts/check-openapi-drift.mjs` en CI |
| Complejidad para un estudiante | Documentación por módulo, ADRs y specs ejecutables |

## Criterio de aceptación

- `pnpm verify` en verde.
- 9/9 E2E en verde contra el stack real.
- `ApplicationModules.verify()` sin violaciones.
- Cada escenario de las specs tiene al menos un test que lo cubre.
