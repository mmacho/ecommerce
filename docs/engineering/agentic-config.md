# Agentic config index

This repo uses multiple agent surfaces. Keep them consistent and route detail by topic.

## Config surfaces

- `AGENTS.md` (root): rules, commands, definition of done (source of truth).
- `apps/backend/AGENTS.md`, `apps/frontend/AGENTS.md`: stack-specific constraints.
- `.agents/skills/*/SKILL.md`: reusable workflows (OpenSpec SDD, Spring Modulith, Angular, Playwright, Flyway/JPA, Vercel/Neon setup).
- `openspec/`: change proposals/specs/design/tasks/archive (spec-first workflow).
- `docs/adr/`: architectural decisions.
- `.github/workflows/`: CI/security gates (CodeQL, Gitleaks).

## Maintenance rules

- Prefer updating the nearest `AGENTS.md` or skill over adding global prompt text.
- Skills must keep valid YAML frontmatter (`name`, `description`) and match folder name.
- Do not duplicate policy across files; link to the source of truth.
- When adding a new guardrail, also add: spec/task, test/check, and doc note.

## Harness phases (OpenSpec 002)

- Phase A: Maven/verify hardening (enforcer, surefire/failsafe, SpotBugs/FindSecBugs, PMD, JaCoCo).
- Phase B: Spring Java Format + no-`var` guard.
- Phase C: Lombok limited policy + JPA static metamodel.
- Phase D: agent config/skills/docs alignment.
- Phase E: frontend/Angular equivalent guardrails.