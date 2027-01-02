# Despliegue - stack gratuito

Objetivo: frontend en **Vercel**, backend JVM en un **tier gratuito**, **PostgreSQL gestionado gratuito** (Neon) e **IdP OIDC** (Logto) para el login BFF del navegador. Todo con secretos por entorno y sin costes.

> Los proveedores cambian sus planes. Verifica cuotas y límites antes de desplegar; este documento explica el *cómo* y el *por qué*, no promete precios.

## 0 - Requisitos locales

| Herramienta | Versión probada |
| --- | --- |
| JDK | 25 (Temurin) |
| Maven | wrapper incluido (`apps/backend/mvnw`) |
| Node | 24.15+ |
| pnpm | 12.x (`corepack enable pnpm`) |
| Docker | 29.x (Compose para PostgreSQL/Mailpit y Testcontainers) |

## 1 - Infra local

```bash
pnpm infra:up
# PostgreSQL 5432 - Mailpit SMTP 1025 - UI http://localhost:8025
```

Backend:

```bash
cd apps/backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

Frontend:

```bash
pnpm frontend:start   # http://localhost:4200
```

Cuentas demo del perfil local: `customer@shopstack.dev / Customer123!` y `admin@shopstack.dev / Admin123!`.

Si el puerto 5432 está ocupado, usa otro mapeo en `infra/docker-compose.yml` y arranca el backend con `--DB_URL=jdbc:postgresql://localhost:<puerto>/shopstack`.

## 2 - Frontend en Vercel

1. Importa el repositorio en Vercel.
2. Root directory: raíz del repo (hay `vercel.json`).
3. Build: `pnpm --filter frontend build` - Output: `apps/frontend/dist/frontend/browser`.
4. Antes del deploy, edita `apps/frontend/src/environments/environment.production.ts` y pon la URL pública del backend (`apiBaseUrl`). Si prefieres mismo origen, configura un rewrite en Vercel.

`vercel.json` incluye el fallback SPA (`/.* -> /index.html`).

## 3 - PostgreSQL gestionado (recomendado: Neon)

1. Crea una base PostgreSQL gratuita.
2. Copia el **connection string** (con `sslmode=require` si el proveedor lo exige).
3. El backend aplicará Flyway al arrancar (schema-per-module: `identity/catalog/cart/orders/payments/notifications` + `events`); no ejecutes SQL a mano.
4. Para el pool, en tiers gratuitos usa pocas conexiones: `DB_POOL_SIZE=5` (Hikari máximo).

Variables:

```text
DB_URL=jdbc:postgresql://<host>:5432/<db>?sslmode=require
DB_USER=<user>
DB_PASSWORD=<password>
DB_POOL_SIZE=5
```

### 3b - Crear el proyecto y la base `shopstack` con la CLI/MCP

Con el CLI de Neon (`neon`, ver `.agents/skills/infra-neon-setup/SKILL.md`) o el MCP de Neon (tools `Neon.*`): crea un proyecto (p. ej. `shopstack`) con su rama por defecto (`main`) y su base por defecto (`neondb`). Si quieres el nombre de base que espera el repo en `DB_URL` (`shopstack`), créala en esa rama:

```sql
CREATE DATABASE shopstack;
```

Luego copia el connection string de la base `shopstack` (tool `get_connection_string`) y convierte a JDBC para `DB_URL`. Al arrancar el backend, Flyway aplicará las migraciones en esa base.

## 4 - Backend en tier gratuito (Render/Koyeb/Fly u otro)

Construye desde `infra/backend.Dockerfile` (contexto: raíz del repo). Configura:

```text
# Base
DB_URL=jdbc:postgresql://<host>/<db>?sslmode=require
DB_USER=<user>
DB_PASSWORD=<password>
DB_POOL_SIZE=5
PORT=10000                 # Render lo inyecta; render.yaml fija 10000

# Seguridad
JWT_SECRET=<openssl rand -base64 48>
PAYMENT_WEBHOOK_SECRET=<openssl rand -hex 24>
CORS_ORIGINS=https://<tu-app>.vercel.app

# Auth BFF navegador (Logto OIDC, confidential)
BFF_ENABLED=true
BFF_LOGTO_ISSUER=https://<tenant>.logto.app/oidc
BFF_LOGTO_CLIENT_ID=<client-id>
BFF_LOGTO_CLIENT_SECRET=<client-secret>
BFF_LOGTO_REDIRECT_URI=https://<backend>/api/auth/bff/callback
BFF_POST_LOGOUT_REDIRECT_URI=https://<tu-app>.vercel.app/
BFF_COOKIE_SECURE=true

# Mail / datos demo
MAIL_HOST=<smtp opcional>
MAIL_PORT=587
EMAIL_ENABLED=false        # o true con proveedor SMTP
SEED_DEMO_DATA=false       # NUNCA true en producción
```

Notas:

- Health check: `/actuator/health`.
- El login web usa **BFF + cookie HttpOnly** con Logto (OIDC); el JWT se mantiene para M2M/MCP (no para sesión de navegador).
- Configura en Logto la Redirect URI (`/api/auth/bff/callback`) y el Post-logout redirect al frontend.
- El Dockerfile ya limita la memoria (`MaxRAMPercentage=75`, GC serial, C1-only) para 512 MB.
- El tier gratuito suele dormir: el primer request puede tardar 10-30 s (cold start). El frontend muestra el estado de carga mientras tanto.
- No uses `SEED_DEMO_DATA=true` en producción.

### 4b - Blueprint Render (opcional)

El repo incluye `infra/render.yaml`, un blueprint de Render que apunta al Dockerfile `infra/backend.Dockerfile` con `dockerContext: .` (raíz del repo) y declara los secretos como variables sin valor (`sync: false`) para que Render los pida al crear el blueprint. Para lanzarlo: en el dashboard de Render, New -> Blueprint y selecciona `infra/render.yaml`. La BD ya está en Neon (sección 3): pega la connection string y usuario/contraseña en los campos que pida el blueprint, y añade `CORS_ORIGINS` con el dominio real del frontend.

## 5 - CORS

`CORS_ORIGINS` debe ser exactamente el origen del frontend (esquema + host + puerto), separado por comas si hay varios. El backend **falla al arrancar** si se configura `*` con credenciales.

## 6 - Rol PostgreSQL de solo lectura (para el MCP `postgres`)

El agente usa un rol sin permisos de escritura (schema-per-module):

```sql
CREATE ROLE shopstack_readonly LOGIN PASSWORD '<password>';
GRANT CONNECT ON DATABASE shopstack TO shopstack_readonly;
GRANT USAGE ON SCHEMA identity, catalog, cart, orders, payments, notifications, events TO shopstack_readonly;
GRANT SELECT ON ALL TABLES IN SCHEMA identity, catalog, cart, orders, payments, notifications, events TO shopstack_readonly;
ALTER DEFAULT PRIVILEGES IN SCHEMA identity, catalog, cart, orders, payments, notifications, events
  GRANT SELECT ON TABLES TO shopstack_readonly;
```

Exporta `PGPASSWORD` antes de abrir OpenCode/Codex (p. ej. `readonly` en local, o el password del rol readonly en entornos gestionados).

## 7 - Troubleshooting

### Docker: `all predefined address pools have been fully subnetted`

Docker no puede crear una red nueva porque el pool de direcciones del daemon está agotado (suele pasar tras muchos proyectos con redes `/16` o `/20`). No es un problema de puertos.

Opciones:

1. **Limpiar redes no usadas** (revisa antes qué proyectos las usan):
   ```bash
   docker network prune
   ```
2. **Ampliar los pools** en la configuración del motor Docker (Rancher Desktop / Docker Desktop) y reiniciar el motor:
   ```json
   {
     "default-address-pools": [
       { "base": "172.17.0.0/16", "size": 24 },
       { "base": "192.168.0.0/16", "size": 20 },
       { "base": "10.213.0.0/16", "size": 24 }
     ]
   }
   ```
3. **Workaround local sin tocar el daemon**: crear la red de este proyecto con una subred explícita libre y las etiquetas de Compose:
   ```bash
   docker network create --subnet 10.213.0.0/24 \
     --label com.docker.compose.network=default \
     --label com.docker.compose.project=shopstack shopstack_default
   ```
   Después `pnpm infra:up` funciona. `docker compose down` eliminará esa red.

## 8 - Checklist de despliegue

- [ ] `JWT_SECRET` y `PAYMENT_WEBHOOK_SECRET` aleatorios y guardados en el gestor de secretos.
- [ ] Logto configurado (app OIDC confidential) y vars `BFF_*` cargadas (`ISSUER`, `CLIENT_ID`, `CLIENT_SECRET`, redirect URIs).
- [ ] `SEED_DEMO_DATA=false`.
- [ ] `CORS_ORIGINS` apunta al dominio real del frontend.
- [ ] `DB_POOL_SIZE` pequeño en el tier gratuito.
- [ ] Migraciones Flyway aplicadas en el primer arranque (logs).
- [ ] `/actuator/health` responde `UP`.
- [ ] `environment.production.ts` apunta al backend real antes del build de Vercel.
- [ ] Cold start aceptado/documentado.

## 9 - Verificación del despliegue completo (Vercel + Render + Neon)

URLs de referencia (ajusta a las tuyas):

- Frontend (Vercel): la URL del proyecto `mmacho/ecommerce`.
- Backend (Render): la URL del servicio `shopstack-backend` (p. ej. `https://shopstack-backend-5dkw.onrender.com`).

Comprobaciones verificadas contra el despliegue real:

1. **Backend health**: `GET /actuator/health` responde `UP` (`{"groups":["liveness","readiness"],"status":"UP"}`).
2. **OpenAPI/Swagger**: `GET /v3/api-docs` responde el JSON OpenAPI (200). Swagger se deja habilitado a propósito.
3. **Login**: las credenciales demo (`customer@shopstack.dev / Customer123!`, `admin@shopstack.dev / Admin123!`) **no** existen en producción porque el blueprint fija `SEED_DEMO_DATA=false`. Para probar el flujo de autenticación:
   - En `/login`, pestaña "Crear cuenta": registra un usuario (p. ej. `tester@shopstack.dev` / `Test1234`).
   - La app navega a `/catalog` con la sesión iniciada automáticamente.
   - Haz "Salir" y vuelve a `/login` con las mismas credenciales: el login correcto redirige a `/catalog`.

Notas del despliegue:

- El servicio Render debe escuchar en el puerto definido por `PORT` (`10000` en `infra/render.yaml`).
- Con `EMAIL_ENABLED=false`, el health check de Mail está desactivado (`MANAGEMENT_HEALTH_MAIL_ENABLED=false`), porque en Render no hay SMTP.
