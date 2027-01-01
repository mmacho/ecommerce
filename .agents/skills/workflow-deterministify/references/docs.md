# Docs Pass

Sources: AGENTS.md files, `.agents/skills/*/SKILL.md`, `docs/engineering/*`, `REVIEW.md`, ADRs, OpenSpec conventions.

For each statement capture:
- source + exact sentence
- scope (backend/frontend/module/path)
- exceptions
- existing enforcement (script/rule/test/CI) if any

Classify:
- **Enforced**: has real check; verify it fails on a real violation case.
- **Convertible**: can be enforced exactly with existing tooling.
- **Skip**: judgment/taste/unclear scope.

Conflicts: if two written statements contradict and code cannot satisfy both, escalate in the single ask. If exception is documented, encode exception, not conflict.