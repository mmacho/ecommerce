# ShopStack

Monorepo de aprendizaje: un e-commerce modular con **Spring Boot 4 + Spring Modulith 2**,
**Angular 22** y **Playwright**, desarrollado con **OpenSpec (SDD)** y un arnés de agentes portable.

El objetivo no es solo que funcione: es que puedas **defender técnicamente cada decisión**.
Por eso cada módulo tiene límites verificados, cada decisión relevante un ADR y cada
comportamiento una spec con escenarios.

## Stack verificado

| Capa | Tecnología |
| --- | --- |
| Lenguaje backend | Java 25 (records, pattern matching, sealed interfaces, virtual threads) |
| Backend | Spring Boot 4.2.1 · Spring Framework 7 · Spring Modulith 2.2.0 · Spring Security 7 |
| Persistencia | Spring Data JPA · Hibernate 7 · Flyway · PostgreSQL 17 |
| API | springdoc-openapi 3.3.0 · RFC 9457 `ProblemDetail` |
| Frontend | Angular 22.3 · TypeScript 6 · standalone · signals · OnPush · `httpResource` · Signal Forms |
| Tests | JUnit 5 · Testcontainers 2 · Awaitility · Vitest · Playwright 1.66 |
| Workspace JS | pnpm 12 · Node 24 |
| SDD / agentes | OpenSpec · Agent Skills · OpenCode · Codex CLI |

## Arquitectura

```mermaid
flowchart LR
  subgraph Browser
    A[Angular 22 SPA]
  end
  A -->|REST / JWT| API[Spring Boot 4]
  subgraph API[Monolito modular · Spring Modulith]
    ID[identity]
    CA[catalog]
    CT[cart]
    OR[orders]
    PA[payments]
    NO[notifications]
    SH[shared]
  end
  OR -->|CatalogApi| CA
  OR -->|PaymentApi| PA
  OR -.->|PaymentSucceeded/Failed| PA
  NO <-. OrderCreatedEvent .- OR
  NO <-. PaymentSucceeded/Failed .- PA
  API --> PG[(PostgreSQL)]
  API --> MP[(Mailpit / SMTP)]
```

- **Monolito modular**, no microservicios: transacciones locales, un despliegue, límites
  verificados por bytecode.
- Comunicación entre módulos por **API pública** o **eventos de dominio** con
  **Transactional Outbox** (`event_publication`). Entrega *at-least-once* → consumidores
  **idempotentes**.
- **Stock con `@Version`**: dos checkouts simultáneos por la última unidad → exactamente uno
  gana, el otro recibe 409.

## Módulos

| Módulo | Responsabilidad | Superficie pública |
| --- | --- | --- |
| `identity` | registro, login JWT, roles `USER`/`ADMIN` | configuración de seguridad |
| `catalog` | productos, categorías, búsqueda con Specifications, stock | `CatalogApi` |
| `cart` | carrito persistente por usuario, cantidades, totales | — |
| `orders` | pedidos, idempotencia, estados, reserva/compensación | `OrderCreatedEvent` |
| `payments` | payment intents, sandbox determinista, webhook simulado | `PaymentApi`, eventos de pago |
| `notifications` | bandeja persistida + email simulado | — |
| `shared` | errores RFC 9457, correlation id, rate limit, principal | módulo abierto |

## Estructura del repositorio

```
.
├── apps/
│   ├── backend/            # Spring Boot + Modulith + Maven Wrapper
│   └── frontend/           # Angular 22
├── e2e/                    # Playwright (POM + fixtures)
├── openspec/               # specs, proposal, design, tasks, archivo
├── docs/adr/               # decisiones arquitectónicas con trade-offs
├── infra/                  # docker-compose, Dockerfile, guía de despliegue
├── .agents/skills/         # skills portables (estándar Agent Skills)
├── .github/workflows/      # CI backend / frontend / e2e
├── scripts/                # verify-all, drift OpenAPI
├── AGENTS.md               # reglas para cualquier agente
├── opencode.json           # config OpenCode
└── .codex/config.toml      # config Codex CLI
```

## Quick start

### Requisitos

- JDK 25 · Node 24.15+ · pnpm 12 (`corepack enable pnpm`) · Docker

### 1 · Infraestructura

```bash
pnpm infra:up        # PostgreSQL :5432 · Mailpit SMTP :1025 / UI :8025
```

### 2 · Backend

```bash
cd apps/backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

En Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

API en `http://localhost:8080` · Swagger UI en `/swagger-ui.html` · health en
`/actuator/health`.

### 3 · Frontend

```bash
pnpm install
pnpm frontend:start
```

App en `http://localhost:4200`.

### Cuentas demo (perfil `local`)

| Rol | Email | Contraseña |
| --- | --- | --- |
| Cliente | `customer@shopstack.dev` | `Customer123!` |
| Admin | `admin@shopstack.dev` | `Admin123!` |

## Comandos

```bash
pnpm verify               # gate completo: backend + frontend + OpenAPI drift
pnpm verify:backend       # Spotless + Checkstyle + Modulith + tests + JaCoCo + SpotBugs + PMD
pnpm verify:frontend      # format check + lint + typecheck + tests + build
pnpm e2e                  # Playwright (requiere backend + BD levantados)
pnpm --filter frontend gen:api   # regenerar cliente tipado desde openapi.json
pnpm infra:up / infra:down
```

Backend directo:

```bash
cd apps/backend
./mvnw test
./mvnw spotless:apply
./mvnw spotless:check checkstyle:check
```

## E2E

9 escenarios Playwright: catálogo + filtros + paginación, carrito + cantidades, pago aprobado
(stock descontado + aviso), pago rechazado (stock liberado + aviso) y errores/estados vacíos.

```bash
pnpm --filter @shopstack/e2e exec playwright install chromium   # una vez
pnpm e2e
```

Ver `e2e/README.md` (incluye cómo reiniciar la BD cuando el stock de prueba se agota).

## Metodología SDD

Ninguna feature se implementa sin pasar por OpenSpec:

```
proposal.md → specs/ → design.md → tasks.md → implementación → verificación → archivo
```

El cambio activo es [`openspec/changes/001-mvp-ecommerce`](openspec/changes/001-mvp-ecommerce/proposal.md).
Convenciones en [`openspec/project.md`](openspec/project.md).

Cada `design.md`/ADR documenta **alternativas descartadas y trade-offs** para que puedas
defender el sistema en una entrevista o revisión.

## Arnés de agentes

- [`AGENTS.md`](AGENTS.md): reglas únicas para OpenCode, Codex y cualquier agente.
- [`.agents/skills/`](.agents/skills): 5 skills portables (`openspec-sdd-workflow`,
  `spring-modulith-module`, `jpa-specification-flyway`, `angular-modern-feature`,
  `playwright-e2e-flow`).
- [`opencode.json`](opencode.json) y [`.codex/config.toml`](.codex/config.toml): mismos MCPs
  (Angular CLI, Playwright, PostgreSQL de solo lectura, Context7) y mismas reglas.
  Context7 viene deshabilitado por defecto porque muchas redes corporativas bloquean
  `*.context7.com`; reactívalo con una línea si tu red lo permite.
- [DeepWiki](https://deepwiki.com/mmacho/ecommerce) - documentación interactiva del proyecto.
- El harness es **fail-closed**: límites de módulos, lint, formato, contrato y tests.

## Testing

| Nivel | Qué demuestra |
| --- | --- |
| `ShopModularityTests` | sin ciclos ni accesos a `internal` ajenos |
| `CatalogModuleTests` | slice de módulo con PostgreSQL real, Specifications y paginación |
| `OrdersFlowTests` | idempotencia, outbox, compensación, concurrencia (201/409) |
| `PaymentSimulatorTests` | resultados sellados, Luhn, escenarios |
| `OpenApiSnapshotTests` | contrato vivo exportado |
| Vitest | shell de Angular |
| Playwright | recorridos completos de usuario |

## Flujo de un checkout

1. `POST /api/orders` con `Idempotency-Key`: reserva stock (`@Version`), guarda el pedido y crea el
   payment intent en **una transacción**; publica `OrderCreatedEvent`.
2. El simulador de pago llama `POST /api/payments/{id}/simulate` con `APPROVED`, `DECLINED` o
   `TIMEOUT`.
3. `payments` publica `PaymentSucceededEvent` o `PaymentFailedEvent` en el outbox.
4. `orders` pasa a `PAID` o a `PAYMENT_FAILED` + libera stock; `notifications` persiste el aviso y
   envía el email a Mailpit.

## Limitaciones conscientes

- Pasarela de pago simulada (el puerto y los eventos sí son reales).
- Sin caducidad de reservas de stock ni refresh tokens.
- Rate limiting en memoria (una instancia).
- Carrera pago/cancelación documentada en [ADR 0004](docs/adr/0004-optimistic-locking-stock-reservation.md).
- El tier gratuito del backend duerme: hay cold starts.

## Índice de documentación

- [Diseño del MVP](openspec/changes/001-mvp-ecommerce/design.md)
- [ADRs](docs/adr/README.md)
- [Despliegue](infra/DEPLOYMENT.md)
- [Guía de agentes](AGENTS.md)
- [Backend](apps/backend/AGENTS.md) · [Frontend](apps/frontend/AGENTS.md)

## Siguientes ejercicios

- Caducidad de reservas con job programado y `@Scheduled`.
- Panel de administración Angular con roles.
- Refresh tokens y revocación.
- Sustituir el sandbox por Stripe (webhooks firmados) manteniendo los eventos.
- Métricas Micrometer + panel de observabilidad.
