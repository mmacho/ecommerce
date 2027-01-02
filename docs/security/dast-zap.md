# DAST local (OWASP ZAP)

Escaneo DAST ligero/manual para ShopStack. No sustituye tests funcionales ni revisión OWASP; aporta señal rápida sobre cabeceras, cookies, exposición y configuración HTTP.

## Requisitos

- Docker Desktop en ejecución.
- App levantada en local (backend y/o frontend según el scan).
- Para scans autenticados: backend con `SHOPSTACK_E2E_AUTH_ENABLED=true` y `SEED_DEMO_DATA=true`.

Los reportes se generan en `.zap-reports/` (ignorado por git).

## 1) BD desechable para full scan (no toca la BD de desarrollo)

La BD de desarrollo usa `infra/docker-compose.yml` (puerto 5432). El full scan usa una BD aislada en 5433:

```powershell
pnpm security:zap:up
# o: docker compose -f infra/docker-compose.zap.yml up -d
```

Arranca el backend apuntando a esa BD (terminal aparte, perfil por defecto, sin docker-compose de Spring):

```powershell
cd apps/backend
$env:DB_URL="jdbc:postgresql://localhost:5433/shopstack?reWriteBatchedInserts=true"
$env:DB_USER="shopstack"
$env:DB_PASSWORD="shopstack"
$env:SEED_DEMO_DATA="true"
$env:SHOPSTACK_E2E_AUTH_ENABLED="true"
$env:JWT_SECRET="local-dev-only-secret-change-me-32-bytes-minimum"
$env:PAYMENT_WEBHOOK_SECRET="local-webhook-secret"
.\mvnw.cmd spring-boot:run
```

Al terminar:

```powershell
pnpm security:zap:down
# o: docker compose -f infra/docker-compose.zap.yml down -v
```

## 2) Orden práctico

### Baseline (rápido, pasivo)

Frontend levantado (`pnpm frontend:start`):

```powershell
pnpm security:zap:baseline
# equivalente:
node scripts/zap-scan.mjs baseline --target http://host.docker.internal:4200
```

También se puede apuntar al backend (`http://host.docker.internal:8080`).

### API scan basado en OpenAPI

Usa el endpoint OpenAPI público del backend (`/v3/api-docs`):

```powershell
pnpm security:zap:api
# equivalente:
node scripts/zap-scan.mjs api --target http://host.docker.internal:8080/v3/api-docs
```

Con autenticación JWT (usa `/api/e2e/auth/token` local, solo para dev):

```powershell
pnpm security:zap:api:auth
# equivalente:
node scripts/zap-scan.mjs api --target http://host.docker.internal:8080/v3/api-docs --auth
```

### Full scan (activo/intrusivo, solo local)

Ejecutar contra la BD desechable ZAP (sección 1), nunca contra prod:

```powershell
pnpm security:zap:full
pnpm security:zap:full:auth
```

El full scan puede crear/modificar datos y disparar flujos; por eso usa la BD aislada.

## Notas

- `host.docker.internal` permite que el contenedor ZAP llegue a la app en el host (Docker Desktop Windows/Mac).
- Si el puerto/URL cambia, usa `--target ...`.
- Para token manual: `--token <jwt>` o `--token-url http://localhost:8080/api/e2e/auth/token`.
- El script usa `ghcr.io/zaproxy/zaproxy:stable` y sale con el código de ZAP (avisos pueden devolver código distinto de 0 según opciones; el script usa `-I` para no fallar por warnings).
- Para un ajuste más fino (reglas/umbrales/contextos), evolucionar a un plan de ZAP Automation Framework.