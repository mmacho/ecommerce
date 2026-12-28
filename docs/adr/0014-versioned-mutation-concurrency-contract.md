# ADR 0014 - Contrato de concurrencia para mutaciones versionadas

- Estado: Aceptado
- Fecha: 2026-12-28
- Relacionado: `shared.web.Etags`, `shared.web.ApiException`/`GlobalExceptionHandler`, módulos `catalog`/`cart`/`orders`/`notifications`/`payments`, tests de contrato OpenAPI y frontend

## Contexto

El sistema expone recursos versionados (`@Version`/ETag) y mutaciones concurrentes (carrito, pedido, producto, notificación, pago). Sin un contrato explícito, clientes y backend pueden divergir en cómo señalar precondiciones, conflictos de negocio y carreras optimistas, generando errores ambiguos (409/400) y regresiones de frontend/contrato.

## Decisión

- Las mutaciones sobre recursos versionados **requieren `If-Match`** con ETag fuerte de la misma versión del agregado (`Etags.parseIfMatch`).
- Mapeo de errores:
  - **428 Precondition Required**: falta `If-Match` cuando la mutación lo exige.
  - **400 Bad Request**: `If-Match` mal formado / forma no soportada.
  - **412 Precondition Failed**: versión obsoleta, mismatch de versión, o carrera de bloqueo optimista (`ObjectOptimisticLockingFailureException` mapeada a 412).
  - **409 Conflict**: solo conflictos de negocio/estado/idempotencia (no carreras de versión).
- La fuente canónica de versión es la del agregado; el DTO puede exponer `version` solo como espejo de la misma fuente. La cabecera `ETag` es la señal de concurrencia para clientes.
- El contrato se protege con tests backend (slice/integración), pruebas frontend y chequeo de drift OpenAPI.

## Alternativas consideradas

- **Usar 409 para todo conflicto**: rechazado. Mezcla conflictos de negocio con precondiciones/concurrencia HTTP y complica el manejo cliente.
- **No exigir `If-Match` (last write wins)**: rechazado. Permite sobrescrituras silenciosas y pérdida de actualizaciones.
- **Versión solo en body (sin ETag/If-Match)**: rechazado. Pierde semántica HTTP estándar, caching/interoperabilidad y validación uniforme en borde.

## Consecuencias

- Positivas: contrato HTTP claro y consistente; clientes saben reintentar/refrescar ante 412/428; menos ambigüedad entre negocio y concurrencia.
- Compromisos: más rigor en clientes/tests; cualquier endpoint versionado nuevo debe seguir la política.
- Verificación: `pnpm verify` + tests de controladores/flujo + OpenAPI drift guard.
