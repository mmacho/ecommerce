# ADR 0005 · PostgreSQL + Flyway + JPA Specifications

- Estado: Aceptado
- Fecha: 2026-12-23
- Relacionado: `V1__init_schema.sql`, `ProductSpecifications`, `application.yml`

## Contexto

El catálogo necesita filtros combinables (texto, categoría, precio, stock) y paginación. El esquema
debe evolucionar de forma auditable y los tests deben correr contra la misma tecnología que
producción.

## Decisión

- **PostgreSQL 17** en local, CI y producción (Testcontainers en tests; nunca H2).
- **Flyway** es la única fuente del esquema; `spring.jpa.hibernate.ddl-auto=validate`.
- Filtros con `Specification<Product>` tipadas, compuestas en el servicio.
- Índices desde la primera migración: FKs, `(active, stock)`, `price`, GIN trigram para búsqueda.
- `@Version` para concurrencia y `timestamptz` para tiempos.

## Alternativas consideradas

- **H2 en tests**: rechazado. No reproduce `pg_trgm`, índices parciales, `timestamptz` ni el
  planificador de PostgreSQL; los tests mentirían.
- **JPQL concatenado**: rechazado. Riesgo de inyección y pérdida de tipos.
- **Querydsl**: potente, pero requiere procesador de anotaciones y más configuración; para este
  catálogo, Specifications es suficiente y es Spring Data nativo.
- **`ddl-auto=update`**: rechazado. Deriva silenciosa e imposible de auditar.

## Consecuencias

- Positivas: esquema reproducible, filtros componibles y testeables, PostgreSQL real en tests.
- Compromisos: Testcontainers exige Docker en CI y local; el arranque de tests es más lento
  (mitigado con un contenedor singleton por JVM).
- La búsqueda `%term%` usa GIN trigram; si crece el volumen, se evaluaría `tsvector`/búsqueda externa.

## Qué debe saber defender el estudiante

Por qué validar el esquema en vez de generarlo, cómo se compone una Specification y qué índices
justifican cada consulta. Cómo demostrar que una migración es segura y reversible (o por qué no se
edita una ya aplicada).
