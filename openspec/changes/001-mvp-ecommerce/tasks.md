# Tareas · MVP e-commerce modular

## 0 · Descubrimiento y especificación

- [x] Definir alcance, módulos y límites del MVP.
- [x] Escribir `proposal.md` con impacto y fuera de alcance.
- [x] Escribir las specs por capacidad con escenarios ejecutables.
- [x] Documentar decisiones, alternativas y trade-offs en `design.md`.
- [x] Registrar ADRs en `docs/adr/`.

## 1 · Backend

- [x] Proyecto Maven con Java 25, Spring Boot 4.2.1, Modulith 2.2.0 y Maven Wrapper.
- [x] `ShopApplication` con `@EnableAsync`.
- [x] `shared`: ProblemDetail, correlation id, rate limit, `CurrentUser`, OpenAPI.
- [x] `identity`: registro, login, JWT HS256, roles, seguridad, seeder local.
- [x] `catalog`: productos, categorías, Specifications, paginación, stock optimista.
- [x] `cart`: carrito persistente por usuario, validación contra catálogo.
- [x] `payments`: intents idempotentes, sandbox sellado, eventos, webhook con secreto.
- [x] `orders`: idempotencia, `@Version`, máquina de estados, reserva/compensación, listeners.
- [x] `notifications`: listeners de eventos, bandeja persistida, email a Mailpit.
- [x] Migraciones Flyway (`V1` esquema, `V2` seed, `V3` outbox) e índices.
- [x] `openapi.json` exportado por test.

## 2 · Frontend

- [x] Angular 22 standalone, zoneless, OnPush, Signals.
- [x] Cliente tipado generado desde OpenAPI (`schema.d.ts` + aliases).
- [x] Auth (login/registro), interceptor JWT, guard de rutas.
- [x] Catálogo con filtros reactivos, paginación y `httpResource`.
- [x] Carrito con cantidades y totales.
- [x] Checkout con simulador de pago (aprobado/rechazado/timeout) y estado del pedido.
- [x] Centro de avisos con contador de no leídos.
- [x] Accesibilidad base y presupuestos estrictos.

## 3 · E2E

- [x] Configuración Playwright, POM y fixtures.
- [x] Escenario catálogo + filtros + paginación.
- [x] Escenario carrito + cantidades.
- [x] Escenario pago aprobado + stock + notificación.
- [x] Escenario pago rechazado + stock intacto + notificación.
- [x] Escenarios de error y estados vacíos.
- [x] Trazas/capturas en fallo y vídeo solo en CI.

## 4 · Arnés, agentes y CI

- [x] `AGENTS.md` raíz + backend + frontend.
- [x] Skills en `.agents/skills` (5).
- [x] `opencode.json`, `.codex/config.toml`.
- [x] Scripts `verify-all.mjs` y `check-openapi-drift.mjs`.
- [x] Workflows `ci-backend.yml`, `ci-frontend.yml`, `ci-e2e.yml`.
- [x] Infra local (docker-compose, Dockerfile) y guía de despliegue.
- [x] README de onboarding.

## 5 · Verificación

- [x] `./mvnw test` (Modulith + Testcontainers + flujos + contrato).
- [x] `pnpm --filter frontend lint && typecheck && build` + unit tests.
- [x] `pnpm --filter @shopstack/e2e test` (9/9).
- [x] `./mvnw spotless:check checkstyle:check`.

## 6 · Cierre

- [ ] Revisión del estudiante.
- [ ] `openspec archive 001-mvp-ecommerce`.
