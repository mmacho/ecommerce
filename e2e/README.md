# E2E · Playwright

Suite desacoplada del monorepo. Usa **Page Object Model**, fixtures y aserciones tanto de UI como de API.

## Requisitos

1. Infra local: `pnpm infra:up` (PostgreSQL + Mailpit).
2. Backend en `http://localhost:8080` con el perfil local:
   ```bash
   cd apps/backend
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
   ```
   (en Windows: `mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"`).
3. Navegador de Playwright (una vez): `pnpm --filter @shopstack/e2e exec playwright install chromium`.

Si la descarga del navegador está bloqueada por la red, puedes reutilizar uno ya instalado:
`PLAYWRIGHT_CHANNEL=msedge` (o `chrome`). En PowerShell:
`$env:PLAYWRIGHT_CHANNEL='msedge'; pnpm e2e`. El vídeo solo se graba en CI (requiere ffmpeg).

Playwright arranca el frontend (`ng serve`) automáticamente si no está ya levantado.

## Ejecutar

```bash
pnpm --filter @shopstack/e2e test          # headless
pnpm --filter @shopstack/e2e test:ui       # modo UI
pnpm --filter @shopstack/e2e report        # abrir el último informe
```

Variables opcionales: `E2E_BASE_URL` (por defecto `http://localhost:4200`) y `E2E_API_URL`
(por defecto `http://localhost:8080`).

## Base de datos limpia

Los tests descuentan stock real. Si el catálogo se queda sin unidades, reinicia los volúmenes:

```bash
docker compose -f infra/docker-compose.yml down -v
pnpm infra:up
```

En CI siempre se parte de una base de datos vacía.

## Convenciones

- Cada test registra un usuario nuevo vía UI (`signedInCustomer`); nunca depende de cuentas seed.
- Los selectores estables viven en `data-testid`; no se usan clases CSS para localizar elementos.
- `trace`, `screenshot` y `video` solo se conservan en reintentos/fallos.
- Workers = 1: la BD es compartida y las aserciones de stock deben ser deterministas.
