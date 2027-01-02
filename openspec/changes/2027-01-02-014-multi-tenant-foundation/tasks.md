# Tasks

## 1. OpenSpec / ADR
- [x] Crear change `2027-01-02-014-multi-tenant-foundation` (proposal/design/tasks/specs).
- [x] Crear ADR `0018-multi-tenant-row-level-foundation.md` y enlazarlo desde el change.

## 2. Plataforma / DB (fundaci��n tenant)
- [ ] A��adir migraci��n Flyway para `tenants` (id/slug/name/status/primary_host/timestamps) con tenant `default` de backfill.
- [ ] A��adir modelo de dominio/repositorio/servicio m��nimo de tenant (owner del m��dulo decidido en dise��o).
- [ ] A��adir `TenantContext` + `TenantResolver` fail-closed (host y/o claim) con limpieza por request.
- [ ] Tests: resoluci��n por host conocido, host desconocido, request sin tenant en endpoint tenant-scoped.

## 3. Seguridad / contexto de autenticaci��n
- [ ] Extender `CurrentUser` y JWT claims para incluir `tenantId`.
- [ ] Validar coherencia tenant-host vs tenant-token (mismatch => rechazo).
- [ ] Adaptar BFF session/cookie flow para persistir y validar `tenant_id`.
- [ ] Adaptar M2M/OIDC para exigir/mapping de tenant; rechazar tokens m��quina sin tenant resoluble.
- [ ] Tests: JWT con tenant v��lido, JWT sin tenant, mismatch host/token, M2M sin tenant.

## 4. Identity tenant-aware
- [ ] A��adir `tenant_id` a `users` y `web_sessions`; cambiar unicidad email a `(tenant_id, email)`.
- [ ] Ajustar registro/login/lookup/sync externo/bootstrap admin para operar por tenant.
- [ ] Ajustar repositorios/consultas de identity para filtrar por `tenant_id`.
- [ ] Tests: mismo email en dos tenants, login correcto por tenant, sesi��n no v��lida en otro tenant, bootstrap admin por tenant.

## 5. Contratos / hardening
- [ ] Documentar regla para slices siguientes: toda entidad/consulta/evento/API de negocio DEBE incluir `tenant_id`.
- [ ] A��adir/actualizar tests de aislamiento (IDOR cross-tenant => 404/no leak) para recursos identity.
- [ ] Actualizar OpenAPI/contratos afectados por claims/respuestas de auth.

## 6. Verificaci��n
- [ ] `cd apps/backend && ./mvnw -B -ntp verify` verde.
- [ ] `pnpm verify` verde.
- [ ] Escenarios OpenSpec cubiertos por tests automatizados.

## 7. Cierre
- [ ] Actualizar estado/tasks.
- [ ] PR/CI verde, review, archive del change.
