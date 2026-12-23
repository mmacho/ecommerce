# platform Specification

## Purpose

TBD - created by archiving change 001-mvp-ecommerce. Update Purpose after archive.

## Requirements

### Requirement: Límites de módulos verificados

El build DEBE ejecutar `ApplicationModules.of(ShopApplication.class).verify()`. No DEBE haber
ciclos ni accesos a paquetes `internal` de otro módulo. Las dependencias cruzadas DEBEN declararse
en `allowedDependencies` y usar interfaces nombradas (`api`, `events`).

#### Scenario: Dependencia ilegal

- **WHEN** un desarrollador importa `com.shopstack.orders.internal...` desde `payments`
- **THEN** el test de modularidad falla y muestra la violación

### Requirement: Outbox persistente

Los eventos de dominio DEBEN guardarse en `event_publication` dentro de la transacción del
productor. La tabla DEBE existir por Flyway y los listeners DEBEN ser idempotentes.

#### Scenario: Reinicio con eventos pendientes

- **WHEN** la aplicación reinicia con publicaciones incompletas
- **THEN** puede republicarlas (`republish-outstanding-events-on-restart`)

### Requirement: Errores RFC 9457

Todas las respuestas de error de la API DEBEN ser `ProblemDetail` con `status`, `title`, `detail`,
`instance`, `code` y `correlationId`. No DEBEN incluir stack traces ni mensajes internos.

#### Scenario: Validación

- **WHEN** falta un campo obligatorio
- **THEN** recibe 400 con `errors: [{field, message}]`

### Requirement: Correlation id

Cada petición DEBE recibir (o generar) un `X-Correlation-Id` seguro, propagado al MDC y al
`ProblemDetail` de error.

#### Scenario: Cabecera entrante

- **WHEN** el cliente envía `X-Correlation-Id: abcdef12`
- **THEN** aparece en los logs de esa petición
- **AND** se devuelve en la respuesta

### Requirement: Esquema solo por Flyway

JPA DEBE ejecutar con `ddl-auto=validate`. Toda tabla, índice o restricción DEBE provenir de una
migración versionada. Las migraciones aplicadas NO DEBEN modificarse.

#### Scenario: Entidad sin migración

- **WHEN** una entidad nueva no tiene tabla
- **THEN** la aplicación no arranca (schema validation)

### Requirement: Contrato OpenAPI sincronizado

Un test DEBE exportar el contrato vivo a `target/openapi.json`. El contrato versionado
(`apps/backend/openapi.json`) y el cliente generado (`schema.d.ts`) DEBEN coincidir; CI DEBE fallar
si hay deriva.

#### Scenario: Endpoint cambia sin regenerar

- **WHEN** se modifica un DTO del backend y no se regenera el cliente
- **THEN** `scripts/check-openapi-drift.mjs` falla

### Requirement: Gates de verificación

El repositorio DEBE ofrecer un comando único (`pnpm verify`) que ejecute: Spotless, Checkstyle,
tests backend (Modulith + Testcontainers + contrato), lint, typecheck y build del frontend, más el
drift check. Los tests NO DEBEN eliminarse ni desactivarse para pasar.

#### Scenario: Formato incorrecto

- **WHEN** un archivo Java no está formateado
- **THEN** `spotless:check` falla

### Requirement: Observabilidad mínima

`/actuator/health` DEBE exponerse (liveness/readiness) y los logs DEBEN incluir el correlation id.

#### Scenario: Health check

- **WHEN** se consulta `/actuator/health`
- **THEN** responde `{"status":"UP"}`

### Requirement: Configuración por entorno

Los secretos (JWT, SMTP, webhook) DEBEN venir de variables de entorno. Los defaults solo DEBEN
existir para desarrollo local y estar marcados como tales. CORS DEBE configurarse por entorno.

#### Scenario: Producción sin secreto

- **WHEN** se despliega con el secreto por defecto
- **THEN** la guía de despliegue exige cambiarlo antes de exponer el servicio

### Requirement: Documentación viva

Cada cambio relevante DEBE tener spec OpenSpec y ADR con alternativas y trade-offs, de forma que el
estudiante pueda defender técnicamente el sistema.

#### Scenario: Decisión nueva

- **WHEN** se elige una tecnología o patrón
- **THEN** existe un ADR numerado con contexto, decisión, alternativas y consecuencias
