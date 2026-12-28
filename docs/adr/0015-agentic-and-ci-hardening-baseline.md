# ADR 0015 - Baseline de hardening agentic, MCP y CI

- Estado: Aceptado
- Fecha: 2026-12-28
- Relacionado: `AGENTS.md`, `.agents/skills/*`, `opencode.json`, `.codex/config.toml`, `.github/workflows/*`, `.github/dependabot.yml`, `SECURITY.md`, `.vscode/*`

## Contexto

El proyecto usa desarrollo agéntico (OpenCode/Codex), MCPs locales/remotos y CI en GitHub Actions. Sin una baseline explícita, la configuración se desalineaba (flags no documentados, mapeo de secretos inconsistente, permisos/actions poco endurecidos) y aumentaba el riesgo de supply-chain, fugas de credenciales o comportamiento no reproducible.

## Decisión

- **Config MCP consistente y documentada**: misma intención en `opencode.json` y `.codex/config.toml`; solo campos soportados; secretos por variables de entorno (`PGPASSWORD` para Postgres MCP readonly).
- **Agentic config portable**: `AGENTS.md` como fuente canónica; skills en `.agents/skills/` validadas por script; VS Code baseline alineada al stack real (Java 25/Spring Boot, Angular 22, pnpm, Docker).
- **CI hardening por defecto**: permisos mínimos (`contents: read`), permisos elevados solo a nivel job cuando se requieren; `persist-credentials: false` en checkout; concurrencia/timeouts; pin de GitHub Actions por SHA completo con comentario de versión; Dependabot para acciones/deps.
- **Seguridad operativa**: secretos nunca en repo; reportes privados según `SECURITY.md`; escaneo SCA/SBOM/gitleaks/code scanning mantenido.

## Alternativas consideradas

- **Mantener tags flotantes (`@v4`) y config mínima**: rechazado. Menor fricción inicial, pero peor postura de supply-chain y más drift.
- **Configurar solo un agente (OpenCode o Codex)**: rechazado. El repo se usa con múltiples agentes y necesita comportamiento equivalente.
- **Endurecer todo con bloqueos máximos**: rechazado por ahora. Se priorizó baseline segura sin romper flujo local (p. ej. pin SHA sí; cambios de branch protection/repositorio quedan en configuración de plataforma).

## Consecuencias

- Positivas: configuración reproducible, menor superficie de supply-chain, menos ambigüedad entre agentes/herramientas.
- Compromisos: mantenimiento periódico de SHAs/config (mitigado por Dependabot y validaciones); algunas protecciones (branch protection, secret scanning settings) requieren configuración en GitHub UI.
- Verificación: parseo de JSON/TOML/YAML, `node scripts/validate-skills.mjs`, `pnpm verify`, y revisión de workflows/docs.
