# Dise?o - 007 Segregaci?n por esquemas de BD por m?dulo

## Contexto
ShopStack es un monolito modular Spring Modulith. Hoy usa un ?nico schema (`public`) y migraciones Flyway planas (`db/migration/V1..V9`).

Referencia: `sivalabs/spring-modular-monolith` (schema por m?dulo + `__root` + `events` schema). Se adopta el patr?n de forma **compatible con historial Flyway existente**.

## Estado actual (real)
- Flyway: `spring.flyway.enabled=true`, `locations=classpath:db/migration` (default, recursivo).
- Modulith: solo `republish-outstanding-events-on-restart=true`; eventos JDBC en `public` por defecto.
- `V3__event_publication.sql` crea `event_publication` en `public` (manual, Flyway-owned).
- Entidades con `@Table(name=...)` sin schema.
- Migraciones aplicadas hasta V9 (incluye `web_sessions` en V9, external identity en V8).
- FKs cross-m?dulo existentes:
  - `carts.user_id -> users(id)`
  - `cart_items.product_id -> products(id)`
  - `orders.user_id -> users(id)`
  - `payment_intents.order_id` (no FK por dise?o), `web_sessions.user_id -> users(id)`

## Decisi?n
Adoptar schema por m?dulo (owner DB por m?dulo) y schema `events` para outbox Modulith, con migraci?n segura V10.

### Mapeo
- `identity` -> schema `identity` (`users`, `web_sessions`)
- `catalog` -> schema `catalog` (`categories`, `products`)
- `cart` -> schema `cart` (`carts`, `cart_items`)
- `orders` -> schema `orders` (`orders`, `order_items`)
- `payments` -> schema `payments` (`payment_intents`)
- `notifications` -> schema `notifications` (`notifications`)
- eventos Modulith -> schema `events` (`event_publication`)

## Configuraci?n
```yaml
spring:
  jpa:
    properties:
      hibernate:
        default_schema: events  # Modulith JPA event_publication entity; ShopStack entities declaran schema expl?cito
  modulith:
    events:
      republish-outstanding-events-on-restart: true
      # schema-initialization disabled (default) - Flyway owns DDL
    # runtime.flyway-enabled: NOT enabled (legacy flat V1-V9 history)
```

No se habilita `spring.modulith.runtime.flyway-enabled` porque requiere que las migraciones est?n organizadas por m?dulo con historial coherente; V1-V9 son legacy planas e inmutables. Flyway est?ndar sigue siendo el runner.

## Estructura Flyway
```text
db/migration/
  V1__...V9__...                         (LEGACY, inmutable, ya aplicado)
  __root/
    V10__create_schemas_and_move_tables.sql  (cross-cutting: crea schemas, mueve tablas)
  identity/   (futuras migraciones)
  catalog/
  cart/
  orders/
  payments/
  notifications/
```

Convenci?n futura: cada migraci?n nueva va en la carpeta del m?dulo propietario. Migraciones cross-cutting (extensiones/schemas) van en `__root/`. Los nombres de versi?n Flyway siguen siendo globalmente ?nicos (`V11__...` etc.), independientemente de la carpeta.

## Cambios Java
- A?adir `schema = "<module>"` en cada `@Table`.
- `BaseEntity` no cambia.
- Mantener IDs UUIDv7, repos JPA y contratos API sin cambios.
- No introducir relaciones JPA cross-m?dulo.

## Estrategia de migraci?n (BD existente, V1-V9 aplicadas)

### Restricci?n
No reescribir V1-V9.

### Estrategia elegida (segura)
V10 (`__root/V10__create_schemas_and_move_tables.sql`):
1. `CREATE SCHEMA IF NOT EXISTS` para `identity`, `catalog`, `cart`, `orders`, `payments`, `notifications`, `events`.
2. Mueve tablas de negocio con `ALTER TABLE IF EXISTS public.<tabla> SET SCHEMA <schema>;` en orden seguro.
3. Mueve `event_publication` de `public` a `events` (si existe en public).
4. Idempotente en cuanto a creaci?n de schemas; el move es no-op si la tabla ya no est? en public.

Esto funciona en:
- **BD nueva**: V1-V9 crean en `public`, V10 mueve a schemas. JPA valida contra schemas.
- **BD existente con datos**: V10 mueve tablas preservando datos, FKs, ?ndices, constraints y secuencias.

### Por qu? no reorganizar V1-V9
Flyway registra ruta/nombre/checksum en `flyway_schema_history`. Mover/renombrar V1-V9 rompe entornos ya migrados. La regla del repo tambi?n lo proh?be.

## FKs cross-m?dulo
**Mantener (decisi?n).** PostgreSQL preserva FKs cross-schema tras `SET SCHEMA`. Eliminarlas requiere cambio de modelo de integridad y no es necesario para el objetivo. Se registra como deuda en ADR.

## Verificaci?n
- `@SpringBootTest` / `@ApplicationModuleTest` / context loads con Testcontainers (BD limpia) => V1-V10 aplican.
- `ShopModularityTests` verde.
- `pnpm verify` verde.
- Smoke SQL (manual/CI): tablas en schemas correctos, `event_publication` en `events`.
