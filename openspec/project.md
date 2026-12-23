# OpenSpec project context

## Purpose

ShopStack is a learning monorepo that teaches how to build, test and ship a modular
e-commerce system with spec-driven development.

## Stack

- Backend: Java 25, Maven, Spring Boot 4.2, Spring Modulith 2.2, Spring Data JPA, Flyway,
  PostgreSQL 17, Spring Security (JWT), springdoc OpenAPI.
- Frontend: Angular 22 standalone, signals, OnPush, `httpResource`, Signal Forms.
- E2E: Playwright (Page Object Model).
- Workspace: pnpm for JS/TS packages; Maven wrapper for the backend.

## Architecture in one paragraph

A modular monolith. Each business capability is a Spring Modulith module with a public `api`
and `events` surface, an `internal` implementation and its own tables. Modules talk through
public APIs or domain events stored in the event publication registry (transactional outbox).
PostgreSQL is the single database, owned by Flyway. The Angular app consumes the generated
OpenAPI contract. Playwright verifies the critical journeys against the real stack.

## Modules

| Module | Owns | Public surface |
| --- | --- | --- |
| identity | users, JWT, roles | security config (no Java API needed by others) |
| catalog | products, categories, stock | `CatalogApi` |
| cart | carts, cart lines | none |
| orders | orders, order lines, idempotency | `OrderCreatedEvent` |
| payments | payment intents, sandbox gateway | `PaymentApi`, `PaymentSucceededEvent`, `PaymentFailedEvent` |
| notifications | inbox + simulated email | none |
| shared | ProblemDetail errors, correlation id, rate limiting, current user | open module |

## Conventions

- Specs are written in Spanish and use **DEBE** as the normative equivalent of RFC 2119
  **SHALL**. `openspec validate` may warn about the missing English keyword; that warning is
  expected and accepted (the change itself validates).
- Change ids are zero-padded: `001-mvp-ecommerce`.
- Proposal headings stay in English (`## Why`, `## What Changes`) because the OpenSpec
  parser matches them literally; their content is written in Spanish.
- One ADR per architectural decision, numbered sequentially in `docs/adr/`.
- Archive a change only after its tasks and scenarios are verified.
- External platform agent setup (Vercel, Neon) is documented in
  `.agents/skills/vercel-agent-setup/SKILL.md` and `.agents/skills/neon-agent-setup/SKILL.md`,
  using the official prompts: https://vercel.com/get-started.md and
  https://neon.com/prompts/agent-setup.md.

## Commands

```bash
pnpm verify
pnpm --filter frontend gen:api
pnpm e2e
```
