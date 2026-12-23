# ADR 0001 · Monorepo único con pnpm para JS/TS y Maven para Java

- Estado: Aceptado
- Fecha: 2026-12-23
- Relacionado: `pnpm-workspace.yaml`, `apps/*`, `e2e`, `infra`

## Contexto

Frontend, E2E y herramientas CLI son TypeScript; el backend es Java/Maven. Necesitamos
reproducibilidad, caché y una única revisión de código que mantenga contrato y consumidor juntos.

## Decisión

Un solo repositorio. El workspace JS/TS se gestiona con **pnpm** (`pnpm-workspace.yaml`:
`apps/frontend`, `e2e`). El backend mantiene su propio ciclo Maven con `mvnw`. Cada `package.json`
sigue siendo estándar: `npm` puede usarse en un subpaquete.

## Alternativas consideradas

- **Repos separados (backend/frontend/e2e)**: rechazado. El contrato OpenAPI y su cliente deben
  cambiar en el mismo commit; los PRs atómicos y la revisión se simplifican con uno solo.
- **Nx/Turborepo**: rechazado por ahora. Añade una capa de abstracción que distrae del objetivo
  de aprendizaje; pnpm ya aporta workspace y `--filter`. Si el repo creciera, Nx sería razonable.
- **npm workspaces**: viable, pero pnpm es más rápido, ahorra disco (hard links al store) y
  bloquea scripts de instalación por defecto (mejor cadena de suministro).

## Consecuencias

- Positivas: un solo `git clone`, contrato y cliente sincronizados, CI por rutas.
- Compromisos: dos toolchains (Node y JDK) en el mismo repo; hay que documentar ambas.
- `pnpm-lock.yaml` es parte del artefacto reproducible: no se edita a mano.

## Qué debe saber defender el estudiante

Por qué un monorepo no implica un único deploy: cada artefacto se despliega por separado (Vercel,
backend en tier gratuito) pero se versiona junto. Y por qué pnpm bloquea postinstall por defecto
(riesgo de cadena de suministro).
