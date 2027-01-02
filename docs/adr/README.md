# Architecture Decision Records

Un ADR por decisión arquitectónica relevante.

## Plantilla

```md
# ADR NNNN - Título

- Estado: Propuesto | Aceptado | Reemplazado por ADR-XXXX
- Fecha: YYYY-MM-DD
- Relacionado: spec / PR / módulo

## Contexto
## Decisión
## Alternativas consideradas
## Consecuencias
## Qué debe saber defender el estudiante
```

## Reglas

- Numeración secuencial; nunca se borra un ADR: se marca como reemplazado.
- Una decisión por ADR, breve pero con alternativas y trade-offs.
- Si una decisión cambia, se escribe un ADR nuevo que referencia al anterior.

## Índice

| ADR | Estado | Título |
| --- | --- | --- |
| [0001](0001-monorepo-pnpm-workspace.md) | Aceptado | Monorepo con pnpm workspace |
| [0002](0002-modular-monolith-spring-modulith.md) | Aceptado | Monolito modular con Spring Modulith |
| [0003](0003-domain-events-outbox.md) | Aceptado | Domain events con outbox |
| [0004](0004-optimistic-locking-stock-reservation.md) | Aceptado | Reserva de stock con optimistic locking |
| [0005](0005-postgres-flyway-specifications.md) | Aceptado | PostgreSQL + Flyway + Specifications |
| [0006](0006-angular-signals-httpresource.md) | Aceptado | Angular signals + httpResource |
| [0007](0007-openapi-contract-generated-client.md) | Aceptado | Contrato OpenAPI y cliente generado |
| [0008](0008-testing-strategy.md) | Aceptado | Estrategia de testing |
| [0009](0009-free-tier-deployment.md) | Aceptado | Despliegue free-tier |
| [0010](0010-agent-harness-portable.md) | Aceptado | Agent harness portable |
| [0011](0011-spring-ai-mcp-server.md) | Aceptado | Spring AI MCP server |
| [0012](0012-modulith-event-schema-flyway-owned.md) | Aceptado | Esquema de event publication de Modulith gestionado por Flyway |
| [0013](0013-hibernate-batching-and-in-padding.md) | Aceptado | Hibernate batching versioned data e IN-clause padding |
| [0014](0014-versioned-mutation-concurrency-contract.md) | Aceptado | Contrato de concurrencia para mutaciones versionadas |
| [0015](0015-agentic-and-ci-hardening-baseline.md) | Aceptado | Baseline de hardening agentic, MCP y CI |
| [0016](0016-schema-per-module-database-segregation.md) | Aceptado | Segregación de BD por schema por módulo (Spring Modulith) |
| [0017](0017-storefront-design-system-and-ux-verification.md) | Aceptado | Storefront design system y verificacion UX |
| [0018](0018-multi-tenant-row-level-foundation.md) | Aceptado | Fundacion multi-tenant row-level (tenant + identity + contexto de seguridad) |
