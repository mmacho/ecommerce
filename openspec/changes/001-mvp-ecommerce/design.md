# Diseño · MVP e-commerce modular

## Contexto

Un único proceso JVM con módulos de Spring Modulith, PostgreSQL y una SPA Angular. Se optimiza
para **aprendizaje verificable**: pocas piezas, límites estrictos y decisiones defendibles.

Restricciones:

- Java 25 / Spring Boot 4 / Spring Modulith 2.
- Presupuesto de despliegue gratuito (frontend Vercel, backend en tier gratuito).
- Un estudiante debe poder entender y defender cada decisión.

## Decisiones

### D1 · Monolito modular en lugar de microservicios

**Decisión**: un solo despliegue con módulos Spring Modulith y límites verificados por bytecode.

**Alternativas**: microservicios (descartado: coste operativo y de infraestructura), paquetes
informales (descartado: los límites se erosionan sin verificación).

**Trade-off**: no hay escalado independiente por módulo; a cambio, transacciones locales,
depuración simple y cero latencia de red entre módulos. La migración a servicios sería posible
porque la comunicación ya es por API/eventos. → `docs/adr/0002-modular-monolith-spring-modulith.md`

### D2 · Eventos de dominio + Outbox (Event Publication Registry)

**Decisión**: publicar `OrderCreatedEvent`, `PaymentSucceededEvent` y `PaymentFailedEvent` en la
misma transacción que cambia el estado. El registry JPA los persiste en `event_publication` y los
entrega a los `@ApplicationModuleListener` tras el commit.

**Alternativas**: llamadas directas entre servicios (descartado: acopla módulos y explota la
transacción); eventos en memoria sin outbox (descartado: se pierden en un crash).

**Trade-off**: entrega *at-least-once* → los listeners deben ser idempotentes. Se acepta por la
durabilidad. → `docs/adr/0003-domain-events-outbox.md`

### D3 · Reserva de stock al crear el pedido + compensación al fallar el pago

**Decisión**: al crear el pedido se decrementa el stock con `@Version`; si el pago falla, un
listener libera la reserva. Si el pago triunfa, la reserva se consolida.

**Alternativas**: descontar solo al pagar (descartado: dos usuarios pueden pagar la última
unidad); descontar al crear y nunca compensar (descartado: stock fantasma).

**Trade-off**: puede haber stock retenido mientras se paga; en producción se añadiría una
caducidad de la reserva. La compensación es una transición de estado idempotente.
→ `docs/adr/0004-optimistic-locking-stock-reservation.md`

### D4 · PostgreSQL + Flyway + Specifications

**Decisión**: PostgreSQL 17 real en todos los entornos (Testcontainers en tests), esquema
versionado con Flyway y `ddl-auto=validate`, filtros con `Specification` tipadas e índices
(GIN trigram para búsqueda).

**Alternativas**: H2 en tests (descartado: no replica PG), JPQL concatenado (descartado:
inyección y pérdida de tipos), `ddl-auto=update` (descartado: deriva silenciosa).

→ `docs/adr/0005-postgres-flyway-specifications.md`

### D5 · Contrato OpenAPI como fuente del cliente Angular

**Decisión**: un test de backend exporta `target/openapi.json`; se versiona en
`apps/backend/openapi.json`; `openapi-typescript` genera `schema.d.ts`; CI falla si hay deriva.

**Alternativas**: tipos escritos a mano (descartado: deriva garantizada), orval/openapi-fetch
(descartado: runtime extra sin beneficio para este tamaño).

→ `docs/adr/0007-openapi-contract-generated-client.md`

### D6 · Angular con Signals, OnPush, `httpResource` y Signal Forms

**Decisión**: componentes standalone, estado con signals, lecturas reactivas con `httpResource`,
formularios con `@angular/forms/signals`. Presupuestos estrictos de bundle.

**Alternativas**: RxJS puro (válido, pero peor ajuste al modelo pedido), NgModules (obsoleto en
Angular moderno), formularios reactivos clásicos (se usan en código legacy, no en el nuevo).

→ `docs/adr/0006-angular-signals-httpresource.md`

### D7 · Seguridad JWT HS256 y autorización por roles

**Decisión**: `identity` emite tokens HS256 con `sub`, `email`, `name`, `role`; Spring Security
7 los valida como resource server. CORS explícito por entorno, nunca `*` con credenciales.

**Alternativas**: sesiones en servidor (descartado: no encaja con SPA + backend separado),
RS256 (más realista para múltiples servicios, sobredimensionado aquí).

**Trade-off**: secreto compartido → rotación manual. Se documenta como simplificación.

### D8 · Arnés SDD y agentes portables

**Decisión**: OpenSpec para el ciclo de vida, ADRs para aprendizaje, Skills estándar en
`.agents/skills`, reglas en `AGENTS.md` y configs equivalentes para OpenCode y Codex.

**Alternativas**: documentación libre (descartado: no repetible), reglas solo en un agente
(descartado: lock-in).

→ `docs/adr/0010-agent-harness-portable.md`

## Flujo de checkout

```text
POST /api/orders (Idempotency-Key)
  └─ tx: validar carrito → reservar stock (@Version) → guardar pedido
         → crear payment intent → publicar OrderCreatedEvent
                     │
                     ▼ (outbox → listener async)
POST /api/payments/{id}/simulate
  └─ tx: PaymentOutcome (Approved | Declined | GatewayError)
         → publicar PaymentSucceededEvent | PaymentFailedEvent
                     │
                     ▼ (outbox → listeners async)
orders: PAID  |  PAYMENT_FAILED + liberar stock
notifications: persistir bandeja + enviar email a Mailpit
```

## Modelo de datos (resumen)

- `orders` no tiene FK a `payment_intents` ni `payment_intents` a `orders`: son módulos
  independientes que comparten solo el id. La UI y los tests verifican la coherencia.
- `event_publication` es del framework, no del dominio.
- Índices desde el inicio: FKs consultadas, `orders(user_id, created_at)`, búsqueda trigram,
  bandeja de avisos por usuario.

## Estrategia de verificación

| Nivel | Herramienta | Qué demuestra |
| --- | --- | --- |
| Arquitectura | `ApplicationModules.verify()` | sin ciclos ni accesos internos |
| Módulo | `@ApplicationModuleTest` + Testcontainers | catálogo con filtros y paginación |
| Integración | `@SpringBootTest` + PostgreSQL | idempotencia, eventos, compensación, concurrencia |
| Contrato | `OpenApiSnapshotTests` + drift check | API y cliente sincronizados |
| Frontend | Vitest + lint + typecheck + build | unidad y presupuestos |
| E2E | Playwright | las 5 rutas críticas del usuario |

## Simplificaciones conscientes frente a producción

- Pago sandbox determinista en lugar de una pasarela real (el puerto y los eventos sí son reales).
- Rate limiting en memoria por instancia (en producción: Redis o gateway).
- Sin caducidad de reservas de stock ni reintentos automáticos de resubmission del outbox.
- Un solo proceso: el outbox no necesita coordinación distribuida.

## Riesgos

| Riesgo | Mitigación |
| --- | --- |
| Carrera pago/cancelación | transiciones guardadas por estado + `@Version`; limitación documentada |
| Evento fallido bloquea el outbox | listeners idempotentes y logs; producción: resubmission/staleness monitor |
| Deriva de contrato | test de snapshot + drift check obligatorio en CI |
| Complejidad del harness | README, ADRs y Skills progresivas |
