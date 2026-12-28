# ADR 0007 · Contrato OpenAPI como fuente del cliente tipado

- Estado: Aceptado
- Fecha: 2026-12-23
- Relacionado: `apps/backend/openapi.json`, `schema.d.ts`, `scripts/check-openapi-drift.mjs`

## Contexto

Backend y frontend se despliegan por separado. Si los tipos del cliente se escriben a mano, se
desincronizan en la primera semana y los errores aparecen en runtime.

## Decisión

1. El backend exporta el contrato vivo desde un test (`OpenApiSnapshotIT`, ejecutado por Failsafe en `verify` →
   `target/openapi.json`).
2. El contrato se versiona en `apps/backend/openapi.json`.
3. `openapi-typescript` genera `apps/frontend/src/app/core/api/schema.d.ts`.
4. `models.ts` define aliases legibles; el código consume esos aliases.
5. CI regenera y compara: cualquier deriva rompe el PR.

## Alternativas consideradas

- **Tipos manuales**: rechazado por deriva garantizada.
- **orval**: genera cliente completo y hooks; buena opción, pero más runtime/magia de la necesaria
  para aprender qué hay debajo.
- **openapi-fetch**: cliente tipado en runtime; se descartó para priorizar `httpResource` y el
  `HttpClient` de Angular, manteniendo solo los tipos generados.

## Consecuencias

- Positivas: un único contrato, errores de integración en compilación, revisión del diff del
  contrato en el PR.
- Compromisos: hay que regenerar tras cada cambio de API; el contrato versionado puede quedar
  obsoleto si el test no se corre. Por eso el build de backend lo produce y CI lo compara.
- `schema.d.ts` está excluido de lint/format: es código generado, no se edita.

## Qué debe saber defender el estudiante

Por qué el contrato debe generarse desde el código que realmente se ejecuta y no desde una
colección de Postman. Qué significa "contract-first" vs "code-first" y cómo un check de deriva
convierte un problema cultural en un gate automático.
