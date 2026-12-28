# ADR 0012 - Spring Modulith event publication schema owned by Flyway

- Estado: Aceptado
- Fecha: 2026-12-27
- Relacionado: `V3__event_publication.sql`, `application.yml`, `application-test.yml`, ADR 0003

## Contexto

ShopStack usa Spring Modulith 2.2 (`spring-modulith-starter-jpa`) con el Event Publication Registry (outbox) en PostgreSQL. El esquema de `event_publication` está versionado en Flyway (`V3__event_publication.sql`) y JPA valida con `ddl-auto=validate`. Spring Modulith ofrece inicialización automática de esquema para el starter JDBC (`spring.modulith.events.jdbc.schema-initialization.enabled`), lo que puede crear una segunda fuente de verdad si se activa.

## Decisión

- **Flyway es la única fuente de verdad** del esquema del event publication registry.
- No se habilita inicialización automática de esquema de Modulith. Con el starter JPA actual no se usa auto-init JDBC; si en el futuro se incorpora `spring-modulith-events-jdbc`/starter JDBC, se debe fijar explícitamente `spring.modulith.events.jdbc.schema-initialization.enabled=false`.
- Cualquier cambio de esquema del registry se hace mediante una nueva migración Flyway (nunca editar `V3` aplicada), alineada con la versión de Spring Modulith en uso.

## Alternativas consideradas

- **Auto-init de Modulith (JDBC)**: rechazada. Duplica la gestión de esquema, rompe la disciplina Flyway/`ddl-auto=validate` y dificulta reproducibilidad/revisión.
- **DDL gestionado por Hibernate**: rechazado (regla de repo: DB owned by Flyway).

## Consecuencias

- Positivas: esquema reproducible, revisado en migraciones, coherente con el resto del modelo.
- Compromisos: al actualizar Spring Modulith hay que revisar si el esquema del registry cambia y añadir migración Flyway correspondiente.
- Verificación: `pnpm verify` / tests de contexto arrancan con Flyway + `validate`; no hay init de esquema por Modulith.
