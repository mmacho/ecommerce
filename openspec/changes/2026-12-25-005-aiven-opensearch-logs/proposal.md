> Estado: **planned / not started** (sin pipeline OpenSearch/log shipper en código/infra).

# Cambio 005 - Logs a Aiven OpenSearch (JSON + shipper)

## Why

Queremos centralizar los logs del backend en **Aiven for OpenSearch** (servicio cloud) para búsqueda y diagnóstico. El objetivo es enviar logs de forma desacoplada, manteniendo el estándar práctico de la industria (logs estructurados JSON a stdout) y sin acoplar la aplicación a OpenSearch ni requerir OTLP.

## What Changes

- **Logging estructurado JSON** en backend (Logback encoder JSON) con campos: timestamp, level, logger, thread, message, exception stacktrace, `service`, `correlationId`, `traceId`, `spanId`.
- **Salida a stdout** (12-factor) como fuente principal; fichero opcional solo si el shipper lo requiere.
- **Integración de envío** mediante shipper/integración (Aiven integration / Fluent Bit / Filebeat / Vector), fuera del código de la app.
- **Configuración por entorno** (dev/local sin envío, prod con shipper/Aiven): credenciales/endpoints en variables de entorno, nunca en repo.
- **Independiente de OTLP**: OTLP queda para trazas (002-harness P1) si se habilita; no se usa para este flujo de logs.

## Fuera de alcance

- Exporter OTLP para logs/trazas (ver `002-harness` P1).
- Dashboards/alertas en OpenSearch (fase posterior).
- Cambios de lógica de negocio.

## Riesgos y mitigación

| Riesgo | Mitigación |
|---|---|
| PII/secrets en logs | Revisar campos logueados; no loggear payloads sensibles/tokens; mantener filtro de secretos |
| Pérdida de logs si app depende de OpenSearch | Envío desacoplado por shipper; app solo escribe stdout |
| Ruido/coste en índice | Nivel por entorno, sampling/filtrado en shipper, política de retención en Aiven |

## Criterio de aceptación

- Logs en JSON válidos con `correlationId/traceId/spanId` visibles.
- App arranca sin OpenSearch local (shipper opcional).
- Sin secretos en repo; config por env vars.
- Documentación de setup Aiven/shipper en `docs/`.
