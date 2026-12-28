---
name: workflow-architecture-diagrams
description: Create/update ShopStack architecture diagrams and one-page visual summaries from real code/specs. Use when changing module boundaries, event flows, or preparing architecture docs/reviews; optionally use the Archify skill (tt-a1i/archify) for diagram generation.
---

# Architecture Diagrams Workflow (ShopStack)

## Goal
Keep architecture visuals accurate and useful for onboarding/reviews. Diagrams explain real boundaries; they do not replace code/specs.

## Source of truth (never invent)
- Code and module boundaries (`@ApplicationModule`, package structure, ArchUnit/Modulith tests).
- Spring Modulith generated docs: `apps/backend/target/spring-modulith-docs/` (`components.puml`, module docs).
- OpenSpec (`openspec/`) and ADRs (`docs/adr/`).

## When to update
- Module dependency/boundary changed.
- Domain event flow changed (producer/listener, outbox flow).
- New cross-module use case/flow worth documenting.
- Before a review/demo/portfolio update.

## How
1. Start from real artifacts: regenerate/check Modulith docs/tests (`./mvnw verify` or module tests).
2. Copy/update source diagram artifacts into `docs/architecture/` (e.g. `modules.puml`, rendered `modules.svg`).
3. For higher-level views (checkout flow, event map, one-page architecture brief), optionally use **Archify** (`tt-a1i/archify`, Apache-2.0) or another diagram tool, but validate against code/spec.
4. Keep diagrams minimal: module boundaries, allowed dependencies, key events, main use-case flow.
5. Version rendered assets used by README/portfolio (`.svg` preferred).

## Output
- `docs/architecture/README.md` (one-page index)
- `docs/architecture/*.puml` / `*.svg` (or equivalent)

## Guardrails
- No invented modules/events/relations.
- Update diagram when boundary/event flow changes in the same change.
- Do not weaken Modulith/ArchUnit checks to “match the diagram”.
