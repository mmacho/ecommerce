# Tareas - 010 Particionado de orders

- [x] Revisar/refinar cambio (design + trade-offs de particionado PostgreSQL).
- [x] Utilidad UUIDv7 -> `partition_date` UTC (`Uuids`) + tests.
- [x] Modelo JPA: `Order`/`OrderItem` con clave compuesta (`@IdClass`) y `partition_date`.
- [x] Repositorio/consultas: lookup por `(id, partition_date)` con fallback controlado no-v7; listado por usuario conserva paginación.
- [x] Use cases/controllers: derivar partition date desde UUIDv7 en lecturas/mutaciones por id (sin cambiar contrato API).
- [x] Migración Flyway (orders module): expand/contract a tablas particionadas mensuales + backfill + swap + índices/constraints/FK compuesta.
- [x] Tests: extracción UUIDv7, routing/lookup por partición, regresión checkout/cancel/list/get/payment events.
- [x] Verificar `pnpm verify`.

## Notes
- PoC: se aceptan migraciones de datos; todos los IDs objetivo deben ser UUIDv7.
- `idempotency_key`/`payment_intent_id` quedan UNIQUE con `partition_date` (limitación PG en tablas particionadas); la unicidad real se apoya en clave determinista + guard de aplicación.
