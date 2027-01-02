[![Quality gate](https://sonarcloud.io/api/project_badges/quality_gate?project=mmacho_ecommerce)](https://sonarcloud.io/summary/new_code?id=mmacho_ecommerce)

<p align="center">
  <img src="shopstack.svg" alt="ShopStack logo" width="180" />
</p>

# ShopStack

> **Desarrollo 100% agéntico:** este proyecto se desarrolla de forma agéntica usando OpenCode/Codex y un arnés de reglas, skills y quality gates.

Monorepo de aprendizaje: un e-commerce modular con **Spring Boot 4 + Spring Modulith 2**, **Angular 22** y **Playwright**, desarrollado con **OpenSpec (SDD)** y configuración agéntica portable.

El objetivo no es solo que funcione: es que puedas **defender técnicamente cada decisión**. Por eso cada módulo tiene límites verificados, cada decisión relevante un ADR y cada comportamiento una spec con escenarios.

## Stack

| Capa | Tecnología |
| --- | --- |
| Lenguaje backend | Java 25 (records, pattern matching, sealed interfaces, virtual threads) |
| Backend | Spring Boot 4.2.1 · Spring Framework 7 · Spring Modulith 2.2.0 · Spring Security 7 |
| Persistencia | Spring Data JPA · Hibernate 7 · Flyway · PostgreSQL 17 |
| API | springdoc-openapi 3.3.1 · RFC 9457 `ProblemDetail` · MCP server (Spring AI, opcional) |
| Frontend | Angular 22.3 · TypeScript 6 · standalone · signals · `httpResource` · Signal Forms |
| Tests | JUnit 5 · Testcontainers 2 · Awaitility · Vitest · Playwright 1.66 |
| Workspace JS | pnpm 12 · Node 24 |
| SDD / agentes | OpenSpec · Agent Skills · OpenCode · Codex CLI |

## Demo y despliegue

| Capa | Plataforma | URL |
| --- | --- | --- |
| Frontend | [Vercel](https://vercel.com) | https://ecommerce-nine-rho-59.vercel.app/catalog |
| Backend API / Swagger | [Render](https://render.com) | https://shopstack-backend-5dkw.onrender.com/swagger-ui/index.html |
| Base de datos | [Neon](https://neon.tech) (PostgreSQL) | Gestionada (cloud) |
| Identidad (IdP OIDC) | [Logto](https://logto.io) | Gestionado (OIDC; BFF del backend) |

> Stack de despliegue: **Vercel** (frontend) + **Neon** (PostgreSQL) + **Render** (backend) + **Logto** (IdP OIDC para login BFF). Planes gratuitos/open-source friendly.

## Arquitectura

```mermaid
flowchart LR
  subgraph Browser
    A[Angular 22 SPA]
  end
  A -->|REST + cookie sesión BFF| API[Spring Boot 4]
  API <-->|OIDC| LOGTO[(Logto IdP)]
  subgraph API[Monolito modular - Spring Modulith]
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

- **Monolito modular**, no microservicios: transacciones locales, un despliegue, límites verificados por bytecode.
- **Frontend SPA (Angular)** con backend **BFF**: la sesión de navegador viaja en cookie `HttpOnly` (servidor), con protección CSRF para mutaciones; el JWT no se expone al navegador (se reserva para M2M/MCP/resource server).
- Comunicación entre módulos por **API pública** o **eventos de dominio** con **Transactional Outbox** (`event_publication` en schema `events`). Entrega *at-least-once* -> consumidores **idempotentes**.
- **Concurrencia optimista**: todas las entidades de negocio extienden `BaseEntity` (`@Version` + auditoría). Stock/checkout usan `@Version`: dos compras simultáneas por la última unidad -> exactamente una gana, la otra recibe conflicto controlado.

## Módulos

| Módulo | Responsabilidad | Superficie pública |
| --- | --- | --- |
| `identity` | registro/login (BFF cookie HttpOnly + OIDC/Logto), JWT para M2M/MCP, roles `USER`/`ADMIN` | configuración de seguridad |
| `catalog` | productos, categorías, búsqueda con Specifications, stock | `CatalogApi` |
| `cart` | carrito persistente por usuario, cantidades, totales | - |
| `orders` | pedidos, idempotencia, estados, reserva/compensación | `OrderCreatedEvent` |
| `payments` | payment intents, sandbox determinista, webhook simulado | `PaymentApi`, eventos de pago |
| `notifications` | bandeja persistida + email simulado | - |
| `shared` | errores RFC 9457, correlation id, rate limit, principal | módulo abierto |

## Cambios funcionales incorporados (storefront UX/UI)

- **Shell y navegación**: skip link a contenido principal, navegación responsive, estados activos/foco visibles y branding consistente.
- **Catálogo**: filtros controlados por estado (búsqueda, categoría, stock y orden), reset visible real, skeleton de carga, estados vacío/error con acción (reintentar/limpiar), tarjetas de producto con mejor jerarquía (precio, stock, CTA) y paginación.
- **Carrito**: confirmación antes de vaciar/eliminar, feedback por operación, controles deshabilitados durante acciones, layout responsive y resumen de compra más claro.
- **Checkout**: flujo por pasos (resumen → pedido → pago), estado de procesamiento asíncrono visible, recuperación ante error (recargar pedido) y mensajes seguros basados en `ProblemDetail`.
- **Avisos**: loading/error/empty states con CTA, lista más legible y acción de marcar como leído.
- **Auth/callback**: pantalla de acceso más clara (Logto) y callback con estado accesible.
- **Accesibilidad base**: landmarks, labels, `aria-live`, foco visible y mejoras de semántica en páginas clave.

## Estructura del repositorio

```text
.
├── apps/
│   ├── backend/            # Spring Boot + Modulith + Maven Wrapper
│   └── frontend/           # Angular 22
├── e2e/                    # Playwright (POM + fixtures)
├── gatling-tests/          # smoke de carga/perf (Gatling, opcional)
├── evals/                  # golden tasks / evals agénticas (rubric)
├── openspec/               # specs, proposal, design, tasks, archivo
├── docs/                  # ADRs, security reviews/runbook, engineering
├── infra/                  # docker-compose, Dockerfile, guía de despliegue
├── config/                 # configuración compartida (p. ej. Checkstyle)
├── .agents/skills/         # skills portables (Agent Skills)
├── .devcontainer/          # entorno reproducible (Dev Container)
├── .github/workflows/      # CI backend/frontend/e2e/agéntica/seguridad
├── scripts/                # verify-all, drift OpenAPI, guards, PR watch
├── AGENTS.md               # reglas para cualquier agente
├── REVIEW.md               # checklist de revisión PR/agente
├── opencode.json           # config OpenCode
└── .codex/config.toml      # config Codex CLI
```

## Quick start

### Requisitos

- JDK 25 · Node 24.15+ · pnpm 12 (`corepack enable pnpm`) · Docker

### Dev Container (opcional)

El repo incluye `.devcontainer/devcontainer.json` (JDK 25 + Node 24 + pnpm + Docker outside of Docker) para un entorno reproducible (VS Code Dev Containers / Codespaces / `devcontainer` CLI).
- **Recomendado en Windows:** ?Clone Repository in Container Volume? (mejor I/O que bind mount).
- Alternativa: ?Reopen in Container? (monta la carpeta local).
- Requisito: Docker Desktop corriendo. Testcontainers usa el socket Docker del host (validar `pnpm verify` dentro del contenedor la primera vez).

### 1 - Infraestructura

```bash
pnpm infra:up        # PostgreSQL :5432 · Mailpit SMTP :1025 / UI :8025
```

### 2 - Backend

```bash
cd apps/backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

En Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

API en `http://localhost:8080` · Swagger UI en `/swagger-ui.html` · health en `/actuator/health`.

### 3 - Frontend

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
pnpm verify                      # gate completo: backend + frontend + OpenAPI drift
pnpm verify:backend              # Spotless + Checkstyle + Modulith + tests + JaCoCo + SpotBugs + PMD
pnpm verify:frontend             # format check + lint + typecheck + tests + build
pnpm e2e                         # Playwright (requiere backend + BD levantados)
pnpm --filter frontend gen:api   # regenerar schema TS desde openapi.json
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

Playwright cubre flujos críticos (catálogo/filtros/paginación, carrito, checkout aprobado/rechazado, errores/estados vacíos) y smoke de accesibilidad.

```bash
pnpm --filter @shopstack/e2e exec playwright install chromium   # una vez
pnpm e2e
```

Ver `e2e/README.md` (incluye cómo reiniciar la BD cuando el stock de prueba se agota).

## Metodología SDD

Ninguna feature se implementa sin pasar por OpenSpec:

```text
proposal.md -> specs/ -> design.md -> tasks.md -> implementación -> verificación -> archivo
```

Cambio MVP archivado: [`openspec/changes/archive/2026-12-23-001-mvp-ecommerce`](openspec/changes/archive/2026-12-23-001-mvp-ecommerce/proposal.md).
Convenciones en [`openspec/project.md`](openspec/project.md).

Cada `design.md`/ADR documenta **alternativas descartadas y trade-offs** para que puedas defender el sistema en una entrevista o revisión.

## Arnés de agentes

- [`AGENTS.md`](AGENTS.md): reglas únicas para OpenCode, Codex y cualquier agente.
- [`.agents/skills/`](.agents/skills): skills portables por dominio (ver [índice](.agents/skills/README.md)).
- [`opencode.json`](opencode.json) y [`.codex/config.toml`](.codex/config.toml): config MCP consistente (codegraph, Angular CLI, Playwright, PostgreSQL readonly, Neon, Vercel).
- [DeepWiki](https://deepwiki.com/mmacho/ecommerce) - documentación interactiva del proyecto.
- El harness es **fail-closed**: límites de módulos, lint, formato, contrato y tests.

### Incorporaciones (Codely Agent Harness adaptado a ShopStack)

Se incorporaron patrones del [Agent Harness de Codely](https://github.com/CodelyTV/agent-harness) (referente en la comunidad), adaptados a las convenciones y toolchain de este repo (sin sustituir OpenSpec ni los gates existentes). Parte de estas prácticas ya se han ejecutado/materializado en el repo (skills/workflows, checks de skills/config agéntica y CI agéntica), no solo documentado:

- **`workflow-git-commit`**: commits con Conventional Commits + body cuando aporta contexto + trailer `Co-Authored-By` (herramienta/modelo/versión/esfuerzo) para trazabilidad/analítica; sin incluir cambios no relacionados.
- **`workflow-create-rule`**: convierte una corrección/convenio repetido en regla determinista (lint/test/script/check) o en doc mínimo cuando no es automatizable (exacto o nada).
- **`workflow-deterministify`**: audita convenciones escritas (`AGENTS.md`/skills/docs) y patrones de código para imponer los deterministas con evidencia red->green y baseline que solo decrece (por área, sin big-bang).
- **`workflow-create-plan`**: plan ligero por fases (vertical slices) solo para trabajo pequeño no-OpenSpec; escala a OpenSpec si toca contrato/DB/seguridad/límites de módulo.
- **`workflow-implement-plan-phase`**: ejecuta **una sola fase/tarea** y para para revisión (sin commit automático). OpenSpec `tasks.md` como fuente prioritaria; `.agents/plans` solo para trabajo pequeño no-OpenSpec.
- **`workflow-create-pull-request`**: PRs con resumen, evidencia (before/after, diagrama o request/response cuando aplica), verificación honesta (comandos reales + lo no comprobado) y riesgo/rollback/deploy steps.
- **Plantillas/review agéntico**: `.github/pull_request_template.md` y `REVIEW.md` actualizados con evidencia/rollback/verificación honesta; golden tasks AG-010/AG-011 para commit co-author y ejecución de una fase OpenSpec.

## Seguridad agéntica (OWASP)

Se incorporó un flujo agéntico y reproducible de revisión de seguridad basado en [OWASP Secure Agent Playbook](https://github.com/OWASP/secure-agent-playbook) (pineado por commit SHA), adaptado al contexto de ShopStack:

- **Playbook OWASP pineado** (`OWASP/secure-agent-playbook@65d4efd2cd0b081d52101e9708792b944e4ddebb`) como procedimiento de referencia (no plugin acoplado).
- **Skills wrapper de ShopStack** en `.agents/skills/security-owasp-*`: `security-owasp-api-review` (API Top 10), `security-owasp-code-review` (Top 10 code/web), `security-owasp-sca-secrets` (SCA CVE + secrets), `security-owasp-mcp-agent` (MCP/agent tooling).
- **Plantilla de evidencia** en `docs/security/reviews/TEMPLATE-owasp-agentic-review.md` (SHA repo/playbook, alcance, comandos, hallazgos CWE/OWASP/OpenCRE, evidencia, confianza, limitaciones). Regla: sin evidencia no se confirma.
- **Runbook** actualizado (`docs/security/runbook.md`) con disparadores (auth/pagos/webhooks/MCP/deps/config), flujo de ejecución y mapeo skill/play.
- **OpenSpec** del cambio: `openspec/changes/2026-12-31-013-owasp-agentic-security/` (proposal/spec/design/tasks).
- **Pilotos iniciales** en `docs/security/reviews/` (SCA+secrets, API identity/orders/payments, MCP/agent) para calibrar ruido antes de hacerlo política.

Los gates deterministas (`pnpm verify`, SpotBugs/FindSecBugs, PMD, tests, Modulith, OpenAPI drift) siguen siendo la verdad de regresión; las reviews OWASP agénticas los complementan con evidencia.


## Testing

| Nivel | Qué demuestra |
| --- | --- |
| `ShopModularityTests` | sin ciclos ni accesos a `internal` ajenos |
| `CatalogModuleIT` | slice de módulo con PostgreSQL real, Specifications y paginación |
| `OrdersFlowIT` | idempotencia, outbox, compensación, concurrencia (201/409) |
| `PaymentSimulatorTests` | resultados sellados, Luhn, escenarios |
| `OpenApiSnapshotIT` | contrato vivo exportado |
| Vitest | componentes/servicios Angular |
| Playwright | recorridos completos de usuario |

## Flujo de un checkout

1. `POST /api/orders` con `Idempotency-Key`: reserva stock (`@Version`), guarda el pedido y crea el payment intent en **una transacción**; publica `OrderCreatedEvent`.
2. El simulador de pago llama `POST /api/payments/{id}/simulate` con `APPROVED`, `DECLINED` o `TIMEOUT`.
3. `payments` publica `PaymentSucceededEvent` o `PaymentFailedEvent` en el outbox.
4. `orders` pasa a `PAID` o a `PAYMENT_FAILED` + libera stock; `notifications` persiste el aviso y envía el email a Mailpit.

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
- [Seguridad](SECURITY.md)
- [Guía de agentes](AGENTS.md)
- [Backend](apps/backend/AGENTS.md) · [Frontend](apps/frontend/AGENTS.md)

## Siguientes ejercicios

- Caducidad de reservas con job programado y `@Scheduled`.
- Panel de administración Angular con roles.
- Refresh tokens y revocación.
- Sustituir el sandbox por Stripe (webhooks firmados) manteniendo los eventos.
- Métricas Micrometer + panel de observabilidad.

## Licencia

[MIT](LICENSE) © 2026 mmacho

## Modelo de datos (PostgreSQL)

> Esquema actual **schema-per-module** (Flyway): migraciones legacy V1-V9 en `db/migration/__root/`, V10 crea/mueve a schemas de módulo, V11 elimina FKs cross-módulo, y `db/migration/orders/V1__partition_orders.sql` particiona pedidos. Todas las entidades de negocio extienden `BaseEntity` (`created_at/updated_at/created_by/updated_by` + `version` para bloqueo optimista).

- **Schemas:** `identity`, `catalog`, `cart`, `orders`, `payments`, `notifications` + `events` (outbox Modulith).
- **FKs intra-módulo:** se mantienen (`cart.cart_items -> cart.carts`, `catalog.products -> catalog.categories`, `orders.order_items -> orders.orders`).
- **Referencias cross-módulo:** solo UUIDs validados por API/aplicación (sin FK DB), p. ej. `carts.user_id`, `cart_items.product_id`, `orders.user_id`, `notifications.user_id/order_id`, `payment_intents.order_id/user_id`.
- **Particionado (PoC):** `orders.orders` y `orders.order_items` están particionadas por mes (`partition_date` / `order_partition_date`, derivada de UUIDv7).

### identity.users

| Column | Type | Nullable | Key | Notes |
| --- | --- | --- | --- | --- |
| id | uuid | no | PK | UUIDv7 |
| email | varchar(200) | no | unique |  |
| password_hash | varchar(100) | yes |  | nullable para usuarios de IdP externo |
| display_name | varchar(120) | no |  |  |
| role | varchar(20) | no |  | `USER`/`ADMIN` |
| external_issuer | varchar(300) | yes | unique (issuer,subject) | IdP OIDC (Logto) |
| external_subject | varchar(300) | yes | unique (issuer,subject) | subject estable por issuer |
| version | bigint | no |  | optimistic lock |
| created_at | timestamptz | no |  |  |
| updated_at | timestamptz | no |  |  |
| created_by | uuid | yes |  |  |
| updated_by | uuid | yes |  |  |

### identity.web_sessions

| Column | Type | Nullable | Key | Notes |
| --- | --- | --- | --- | --- |
| id | uuid | no | PK | cookie opaco (BFF) |
| user_id | uuid | no | index | referencia a `identity.users` (app) |
| expires_at | timestamptz | no | index | expiración absoluta |
| revoked_at | timestamptz | yes |  | logout/revocación |
| last_seen_at | timestamptz | no |  |  |
| ip_address | varchar(64) | yes |  |  |
| user_agent | varchar(512) | yes |  |  |
| version | bigint | no |  | optimistic lock |
| created_at | timestamptz | no |  |  |
| updated_at | timestamptz | no |  |  |
| created_by | uuid | yes |  |  |
| updated_by | uuid | yes |  |  |

### catalog.categories

| Column | Type | Nullable | Key | Notes |
| --- | --- | --- | --- | --- |
| id | uuid | no | PK |  |
| slug | varchar(80) | no | unique |  |
| name | varchar(120) | no |  |  |
| version | bigint | no |  |  |
| created_at | timestamptz | no |  |  |
| updated_at | timestamptz | no |  |  |
| created_by | uuid | yes |  |  |
| updated_by | uuid | yes |  |  |

### catalog.products

| Column | Type | Nullable | Key | Notes |
| --- | --- | --- | --- | --- |
| id | uuid | no | PK |  |
| name | varchar(160) | no |  |  |
| slug | varchar(180) | no | unique |  |
| description | varchar(2000) | no |  |  |
| price | numeric(12,2) | no |  | > 0 |
| stock | integer | no |  | >= 0, `@Version` en checkout |
| category_id | uuid | no | FK | `catalog.categories.id` |
| active | boolean | no |  |  |
| version | bigint | no |  | optimistic lock |
| created_at | timestamptz | no |  |  |
| updated_at | timestamptz | no |  |  |
| created_by | uuid | yes |  |  |
| updated_by | uuid | yes |  |  |

### cart.carts

| Column | Type | Nullable | Key | Notes |
| --- | --- | --- | --- | --- |
| id | uuid | no | PK |  |
| user_id | uuid | no | unique | referencia a usuario (app/API; sin FK cross-módulo) |
| version | bigint | no |  |  |
| created_at | timestamptz | no |  |  |
| updated_at | timestamptz | no |  |  |
| created_by | uuid | yes |  |  |
| updated_by | uuid | yes |  |  |

### cart.cart_items

| Column | Type | Nullable | Key | Notes |
| --- | --- | --- | --- | --- |
| id | uuid | no | PK |  |
| cart_id | uuid | no | FK | `cart.carts.id` |
| product_id | uuid | no |  | referencia a producto (app/API; sin FK cross-módulo) |
| product_name | varchar(160) | no |  | snapshot |
| unit_price | numeric(12,2) | no |  | snapshot |
| quantity | integer | no |  | > 0 |
| version | bigint | no |  |  |
| created_at | timestamptz | no |  |  |
| updated_at | timestamptz | no |  |  |
| created_by | uuid | yes |  |  |
| updated_by | uuid | yes |  |  |

### orders.orders (particionada por mes)

| Column | Type | Nullable | Key | Notes |
| --- | --- | --- | --- | --- |
| id | uuid | no | PK (id, partition_date) | UUIDv7 |
| partition_date | date | no | PK/index | derivada de UUIDv7 |
| user_id | uuid | no | index | referencia a usuario (app/API; sin FK cross-módulo) |
| customer_email | varchar(200) | no |  |  |
| status | varchar(30) | no | index |  |
| total | numeric(12,2) | no |  |  |
| payment_intent_id | uuid | yes | unique (con partition_date) |  |
| idempotency_key | varchar(120) | no | unique (con partition_date) |  |
| failure_reason | varchar(300) | yes |  |  |
| version | bigint | no |  | optimistic lock |
| created_at | timestamptz | no |  |  |
| updated_at | timestamptz | no |  |  |
| created_by | uuid | yes |  |  |
| updated_by | uuid | yes |  |  |

### orders.order_items (particionada por mes)

| Column | Type | Nullable | Key | Notes |
| --- | --- | --- | --- | --- |
| id | uuid | no | PK (id, order_partition_date) |  |
| order_partition_date | date | no | PK/index | alineada con la partición del pedido |
| order_id | uuid | no | FK | `orders.orders(id, partition_date)` |
| product_id | uuid | no |  | referencia a producto (app/API) |
| product_name | varchar(160) | no |  | snapshot |
| quantity | integer | no |  | > 0 |
| unit_price | numeric(12,2) | no |  |  |
| version | bigint | no |  |  |
| created_at | timestamptz | no |  |  |
| updated_at | timestamptz | no |  |  |
| created_by | uuid | yes |  |  |
| updated_by | uuid | yes |  |  |

### payments.payment_intents

| Column | Type | Nullable | Key | Notes |
| --- | --- | --- | --- | --- |
| id | uuid | no | PK |  |
| order_id | uuid | no |  | referencia a pedido (app/API) |
| user_id | uuid | no |  | referencia a usuario (app/API) |
| customer_email | varchar(200) | no |  |  |
| amount | numeric(12,2) | no |  | > 0 |
| currency | varchar(3) | no |  |  |
| status | varchar(20) | no |  |  |
| provider_reference | varchar(120) | yes |  |  |
| failure_reason | varchar(300) | yes |  |  |
| idempotency_key | varchar(120) | no | unique |  |
| version | bigint | no |  |  |
| created_at | timestamptz | no |  |  |
| updated_at | timestamptz | no |  |  |
| created_by | uuid | yes |  |  |
| updated_by | uuid | yes |  |  |

### notifications.notifications

| Column | Type | Nullable | Key | Notes |
| --- | --- | --- | --- | --- |
| id | uuid | no | PK |  |
| user_id | uuid | no |  | referencia a usuario (app/API) |
| order_id | uuid | yes |  | referencia a pedido (app/API) |
| type | varchar(30) | no |  |  |
| subject | varchar(200) | no |  |  |
| body | varchar(1000) | no |  |  |
| read | boolean | no |  |  |
| created_at | timestamptz | no |  |  |
| version | bigint | no |  |  |
| updated_at | timestamptz | no |  |  |
| created_by | uuid | yes |  |  |
| updated_by | uuid | yes |  |  |

### events.event_publication (outbox Modulith)

| Column | Type | Nullable | Key | Notes |
| --- | --- | --- | --- | --- |
| id | uuid | no | PK |  |
| listener_id | text | no |  |  |
| event_type | text | no |  |  |
| serialized_event | text | no |  |  |
| publication_date | timestamptz | no |  |  |
| completion_date | timestamptz | yes | index |  |
| status | text | yes |  |  |
| completion_attempts | integer | yes |  |  |
| last_resubmission_date | timestamptz | yes |  |  |
