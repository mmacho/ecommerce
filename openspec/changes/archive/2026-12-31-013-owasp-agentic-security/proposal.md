# 013 — OWASP agentic security review (reproducible)

## Why

ShopStack ya tiene un harness determinista sólido (`pnpm verify`: format/lint, Modulith, JaCoCo, SpotBugs+FindSecBugs, PMD, tests, OpenAPI drift), pero no tiene un procedimiento agéntico reproducible para revisiones de seguridad OWASP con evidencia trazable. Las revisiones ad-hoc dependen del prompt y producen resultados poco comparables.

[OWASP Secure Agent Playbook](https://github.com/OWASP/secure-agent-playbook) aporta plays estructurados (OWASP Top 10 / API Top 10 / ASVS / MCP/agent risks) con hallazgos basados en evidencia (CWE, OpenCRE, severidad, remediación). Encaja como capa procedimental sobre el harness existente, no como sustituto.

## What Changes

- Adoptar OWASP Secure Agent Playbook como **referencia pineada** (commit/tag) para revisiones de seguridad agénticas; no copiar el plugin completo.
- Añadir skills-wrapper nativas de ShopStack (`.agents/skills/security-owasp-*`) que acotan cada play al contexto real del repo (AGENTS, módulos, superficies sensibles, formato de salida).
- Definir flujo reproducible: disparadores, alcance, comandos/evidencia mínima, plantilla de hallazgos y ubicación de reportes (`docs/security/reviews/`).
- Separar controles **deterministas** (SCA/secrets en CI/gate, cuando se adopten) de revisiones **agénticas con evidencia** (code/API/web/MCP review).
- Integrar el gate de seguridad en OpenSpec: cambios que tocan auth/pagos/webhooks/MCP/deps/config seguridad deben declarar revisión OWASP aplicable en `design.md`/`tasks.md` y dejar evidencia en verify.

## Capabilities

- `security-agentic-review`: procedimiento agéntico OWASP reproducible para ShopStack (selección de play, contexto, ejecución, evidencia, reporte y trazabilidad).

## Impact

- **Docs/skills**: `.agents/skills/` (nuevas skills `security-owasp-*`), `.agents/skills/README.md`, posible `docs/engineering/agentic-config.md`.
- **Security evidence**: `docs/security/reviews/` (reportes versionados) y plantilla de hallazgo.
- **OpenSpec workflow**: guía para enlazar revisión de seguridad en `design.md`/`tasks.md` de cambios sensibles.
- **CI/scripts (opcional por fases)**: scripts/gates deterministas para secrets/SCA; no sustituye `pnpm verify`.
- **Código runtime**: ninguno en esta fase (proceso/harness). Hallazgos derivados se tratarán en cambios separados.

## Out of scope

- Instalar el plugin Claude/marketplace dentro del repo o depender de una UI concreta.
- Reemplazar SpotBugs/FindSecBugs, Checkstyle, PMD, JaCoCo, tests o Modulith.
- Declarar “seguro” solo por salida del agente sin evidencia reproducible.
- Cobertura LLM prompt-injection/runtime agentic del producto (ShopStack no es app LLM); solo superficie MCP/tooling cuando aplique.
- Remediar todos los hallazgos existentes en este mismo cambio (se priorizan y abren cambios follow-up).
