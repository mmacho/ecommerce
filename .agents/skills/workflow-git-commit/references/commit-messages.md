# Commit Messages (Conventional Commits)

## Format
```text
type(scope): summary

[optional body]

[optional footers]
Co-Authored-By: ...
```

## Types
- `feat`: new behavior/feature
- `fix`: bug fix
- `docs`: docs/specs/AGENTS/skills only
- `refactor`: internal change, no behavior change
- `test`: tests only
- `chore`: tooling/maintenance
- `build`: build/deps/config
- `ci`: CI workflows

## Rules
- Summary: imperative, specific, <= 72 chars, no trailing period.
- Scope: optional but useful (`backend`, `frontend`, `openspec`, `agent-harness`, module name).
- Body: include only when "why/context" is not obvious from summary. Explain why, not line-by-line what.
- Breaking change: `!` or `BREAKING CHANGE:` footer.
- Do not claim tests/verify passed unless they were actually run.

## Examples
- `feat(catalog): add product search by category`
- `fix(auth): prevent session version bump on read path`
- `docs(openspec): add 013 agent harness codely skills change`