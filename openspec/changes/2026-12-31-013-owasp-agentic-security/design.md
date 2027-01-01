# Design — 013 OWASP agentic security review

## Context

ShopStack es un monorepo (Spring Boot modulith + Angular + OpenSpec + skills de agente). El riesgo principal para seguridad agéntica es la variabilidad: prompts ad-hoc, contexto incompleto y hallazgos sin evidencia. El playbook OWASP aporta procedimientos, pero está orientado a Claude plugin; aquí debe integrarse de forma portable y alineada al harness existente.

Superficies sensibles reales del repo:
- Backend: API REST (`/api/**`), JWT stateless, ownership/BOLA, pagos/webhooks, Flyway, config/secretos, headers/CORS.
- MCP: endpoint opcional `/mcp` (deshabilitado por defecto; autenticado cuando se habilita).
- Frontend: Angular SPA, manejo de sesión/auth, rendering de datos, dependencias npm.
- Toolchain agéntica: `AGENTS.md`, `.agents/skills/`, MCP servers configurados.

## Goals

- Hacer las revisiones OWASP **reproducibles** (mismo play + mismo alcance + misma plantilla = resultado comparable).
- Hacerlas **agentic-safe**: contexto mínimo correcto, reglas del repo prioritarias, evidencia obligatoria.
- Integrarlas al flujo OpenSpec/PR sin romper el harness determinista.

## Non-goals

- No construir un scanner nuevo ni un SaaS de seguridad.
- No bloquear CI por juicios LLM no deterministas.
- No modificar runtime/producto salvo cambios de seguridad derivados y separados.

## Decision 1 — Fuente pineada, consumo portable

- Mantener OWASP Secure Agent Playbook como referencia externa pineada por commit SHA (y tag/versión si existe) en la doc/skill wrapper.
- No vendorizar el árbol completo inicialmente; los wrappers enlazan al play específico y resumen el procedimiento mínimo.
- Actualización manual y consciente (bump de SHA) para evitar drift silencioso.

Rationale: reproducibilidad y bajo ruido. Alternativa descartada: copiar todo el plugin (peso, desincronización, licencias/notices a mantener).

## Decision 2 — Wrappers de ShopStack (Context Engineering)

Crear skills finas en `.agents/skills/` (una por superficie) que:
- declaran **cuándo** aplicar (trigger);
- fijan **inputs** (rutas, diff, módulo, endpoint, config);
- cargan el play OWASP correspondiente;
- inyectan invariantes de ShopStack (AGENTS, boundaries, no secretos, DTOs, auth default-deny, MCP sensible);
- exigen salida con la plantilla de hallazgo.

Wrappers iniciales propuestos:
- `security-owasp-api-review` → play `api-security-review` (controllers/use cases OpenAPI).
- `security-owasp-code-review` → `code-review-security`/`web-security-review` (backend/frontend).
- `security-owasp-sca-secrets` → `sca-audit` + `secrets-scan` (deps/config/CI).
- `security-owasp-mcp-agent` → `mcp-server-review` + `agent-security-audit` (solo cuando aplica).

## Decision 3 — Contrato de evidencia (Harness)

Cada ejecución produce un reporte en `docs/security/reviews/YYYY-MM-DD-<scope>.md` con:
- metadata: fecha, SHA del repo, SHA del playbook, play(s), alcance (paths/módulos), ejecutor (agente/humano), comandos corridos.
- resumen: recuento por severidad, estado (confirmado/hipótesis).
- hallazgos: `id`, severidad, CWE, OWASP ref, OpenCRE (si aplica), ubicación `file:line`, evidencia, impacto, remediación, confianza.
- limitaciones/no cubierto.

Regla: sin evidencia concreta no se marca como confirmado; se etiqueta hipótesis o se descarta.

## Decision 4 — Separación determinista vs agéntica

- **Determinista (CI/harness, candidato a gate)**: `pnpm verify` existente + (fase siguiente) secrets scan y SCA reproducibles con herramienta fijada.
- **Agéntico (revisión estructurada)**: interpretación OWASP/API/MCP; requiere evidencia y revisión humana para aceptación.
- No bloquear merges por un “score” LLM; sí bloquear por gates deterministas y por hallazgos confirmados críticos aceptados en el proceso.

## Decision 5 — Integración OpenSpec

Para cambios sensibles (auth/identity, pagos/webhook, secretos/config, exposición de endpoint, MCP, dependencias críticas):
- `proposal/design` identifica superficie y plays aplicables.
- `tasks.md` incluye tarea de revisión OWASP + ruta de reporte.
- verify exige reporte o justificación “no aplica”.

## Risks / Trade-offs

- **No determinismo LLM** → mitigar con play pineado, alcance fijo, plantilla y evidencia.
- **Falsos positivos / ruido** → skill wrapper con contexto de repo + confianza + revisión humana.
- **Deriva upstream** → SHA pineado; bump explícito.
- **Fricción de proceso** → aplicar solo por disparadores/superficie, no en todo cambio.

## Migration / Rollout

1. Fase A (este cambio): documentar proceso + crear wrappers + plantilla de reporte + piloto manual.
2. Fase B: automatizar secrets/SCA determinista en script/CI.
3. Fase C: ajustar disparadores según ruido y hallazgos reales.
