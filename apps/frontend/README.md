# Frontend · Angular 22

SPA standalone del storefront ShopStack: catálogo, carrito, checkout simulado y centro de avisos.

- Reglas locales: [`AGENTS.md`](AGENTS.md)
- Onboarding general: [`../../README.md`](../../README.md)
- Contrato tipado: `src/app/core/api/schema.d.ts` (generado, no editar)

```bash
pnpm --filter frontend start
pnpm --filter frontend gen:api
pnpm --filter frontend lint
pnpm --filter frontend typecheck
pnpm --filter frontend build
pnpm --filter frontend test
```
