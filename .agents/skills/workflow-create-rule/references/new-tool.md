# New Tool / New Check (last resort)

Use only when existing tools cannot enforce the convention exactly.

- Prefer a standard, free, actively maintained tool compatible with repo stack.
- Install only with explicit user approval.
- For structural Java conventions, prefer ArchUnit/Modulith tests over adding new lint tooling.
- For repo conventions, prefer a small `scripts/*.mjs` check wired to `pnpm verify`/CI.
- A group of one convention rarely justifies a new dependency.
- New dependency/check must have: command, baseline strategy, CI wiring, and red->green proof.