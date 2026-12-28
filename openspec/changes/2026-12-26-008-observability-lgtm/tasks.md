# Tareas - 008 Observabilidad (LGTM + OTLP)

> Estado: **parcial** (base de observabilidad en app; stack LGTM/Prometheus completo pendiente).

## 0. CQRS-lite (completado / sustituido por esta propuesta)
- [x] CQRS-lite implementado (handlers command/query por módulo).
- [x] Evolución aplicada: slices por caso de uso (controller por caso de uso, command/query DTO, handler @Validated, use case, mappers/finders inyectables, ResponseEntity, OpenAPI).

## 1. Observabilidad base
- [x] Añadir config Actuator/OTLP por properties/env (tracing sampling/export, OTLP endpoint, probes, actuator exposure base) en `application.yml`.
- [ ] Exponer Prometheus scrape endpoint (`/actuator/prometheus`) con seguridad adecuada.
- [ ] Verificar export OTLP traces/metrics (local collector / Grafana Cloud).
- [ ] Documentar variables de entorno y runbook (local + Grafana Cloud free tier).
- [ ] Añadir pruebas/config checks mínimas (context loads, actuator exposure esperado).
