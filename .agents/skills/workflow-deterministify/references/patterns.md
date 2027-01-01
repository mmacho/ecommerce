# Patterns Pass

Mine only when asked (or no-mode run). Scope to path/area when provided.

Look for competing ways to do same job:
- backend: controller/handler/use case patterns, validation, error mapping, tx boundaries, module boundaries, test naming/slices
- frontend: state/data-loading, API calls, forms, error/loading states, test selectors
- infra/scripts: workflow/script conventions

For each variant record: signature, file count, first/last seen (git history), canonical example, docs intent.

Verdict:
- **Legacy remnant** / **Regression**: propose winner.
- **Conflict**: ask (intent > direction > volume).
- **No clear winner**: report only, no rule.

Never enforce a pattern with no clear winner. Never guess "current" without evidence.