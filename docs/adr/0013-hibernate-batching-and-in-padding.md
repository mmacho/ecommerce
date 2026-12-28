# ADR 0013 - Hibernate batching versioned data and IN-clause parameter padding

- Estado: Aceptado
- Fecha: 2026-12-27
- Relacionado: `application.yml`, `BaseEntity` (`@Version`), ADR 0005

## Contexto

El backend usa PostgreSQL + Spring Data JPA/Hibernate con entidades versionadas (`@Version` en `BaseEntity`) y batching JDBC habilitado (`hibernate.jdbc.batch_size`, `order_inserts`, `order_updates`, `reWriteBatchedInserts=true`). Faltaba fijar explícitamente dos ajustes recomendados por la documentación de Hibernate y la práctica aceptada (Vlad Mihalcea) para este escenario.

## Decisión

- Habilitar `hibernate.jdbc.batch_versioned_data=true`: permite batchear updates de entidades versionadas de forma segura.
- Habilitar `hibernate.query.in_clause_parameter_padding=true`: reduce variantes de planes SQL para cláusulas `IN (...)` con distinto número de parámetros.

## Alternativas consideradas

- **Dejar defaults implícitos**: rechazado. La configuración queda ambigua y depende de la versión de Hibernate.
- **Solo documentar**: rechazado. Son ajustes seguros y alineados con la config de batching ya existente.

## Consecuencias

- Positivas: mejor aprovechamiento del batching en updates versionados y mejor reutilización de planes para consultas con `IN`.
- Compromisos: cambios de bajo riesgo pero globales; cualquier ajuste futuro debe validarse con evidencia (tests/metrics) antes de modificar valores.
