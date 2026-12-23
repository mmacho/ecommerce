---
name: openspec-sdd-workflow
description: Run the spec-driven development loop for this repo with OpenSpec. Use when planning, specifying, implementing, verifying or archiving a feature so proposal, specs, design and tasks stay in sync before any code is written.
---

# OpenSpec SDD workflow

## When to use

Any non-trivial change: new endpoint, new screen, schema change, architecture decision. Trivial
typos or dependency bumps can skip the loop.

## The loop (never skip steps)

1. **Proposal** — `openspec/changes/<id>/proposal.md`
   - Why now, what changes, capabilities affected, impact (modules, DB, contract, UI).
   - Out of scope list: what you deliberately leave for later.
2. **Specs** — `specs/<capability>/spec.md` per affected capability.
   - `## ADDED|MODIFIED|REMOVED Requirements`
   - `### Requirement: <name>` with a normative sentence (SHALL / DEBE).
   - At least one `#### Scenario:` with WHEN/THEN (and AND) bullets.
3. **Design** — `design.md`
   - Context, decision, alternatives considered, trade-offs, risks.
   - Link an ADR in `docs/adr/` when the decision outlives this change.
4. **Tasks** — `tasks.md`
   - Small, verifiable checkboxes grouped by module (backend, frontend, e2e, docs).
5. **Implementation** — one task at a time; keep the spec open next to the code.
6. **Verification** — tests + `pnpm verify`; tick tasks only when the scenario is covered.
7. **Archive** — after review: `openspec archive <id>` (moves the change into
   `openspec/changes/archive/` and merges deltas into `openspec/specs/`).

## Quality bar for a spec

- One requirement = one observable behaviour, not an implementation detail.
- Scenarios are executable: they read like a test name.
- Every error path (404, 409, 429, payment failure) has a scenario.
- Security and authorization requirements are explicit.
- No "etc.", no vague "should work".

## Anti-vibe-coding clause

Every `design.md` (or linked ADR) must answer:

- What alternatives did I reject and why?
- What is the failure mode of this choice?
- What would I measure in production?
- Which part is a learning simplification vs production-ready?

If you cannot answer those, the design is not finished.

## Checklist

```
[ ] proposal.md with impact + out of scope
[ ] specs with SHALL requirements and WHEN/THEN scenarios
[ ] design.md with alternatives and trade-offs
[ ] tasks.md with verifiable items
[ ] tests cover every scenario
[ ] ADR added for architectural decisions
[ ] tasks ticked + change archived
```
