# Tasks — 013 OWASP agentic security review

## 1. OpenSpec / baseline
- [ ] 1.1 Confirmar alcance y nombre final del cambio (`2026-12-31-013-owasp-agentic-security`) y alinear con `011-security-hardening-backlog`.
- [x] 1.2 Fijar referencia upstream de OWASP Secure Agent Playbook (repo + commit SHA + licencia/NOTICE relevante). (pineado: `OWASP/secure-agent-playbook@65d4efd2cd0b081d52101e9708792b944e4ddebb`, 2026-10-15, v0.2.11 line; licencia CC-BY-4.0 seg�n upstream).

## 2. Repo context (Context Engineering)
- [x] 2.1 Crear skill wrapper `.agents/skills/security-owasp-api-review/SKILL.md` (play `api-security-review`, scope API Spring/OpenAPI/ownership).
- [x] 2.2 Crear skill wrapper `.agents/skills/security-owasp-code-review/SKILL.md` (plays `code-review-security`/`web-security-review`, scope backend+frontend).
- [x] 2.3 Crear skill wrapper `.agents/skills/security-owasp-sca-secrets/SKILL.md` (plays `sca-audit` + `secrets-scan`, deps/config/CI).
- [x] 2.4 Crear skill wrapper `.agents/skills/security-owasp-mcp-agent/SKILL.md` (plays `mcp-server-review` + `agent-security-audit`, solo superficie MCP/tooling).
- [ ] 2.5 Actualizar `.agents/skills/README.md` con los triggers y cuándo NO usarlos.

## 3. Harness / evidencia reproducible
- [x] 3.1 Crear plantilla `docs/security/reviews/TEMPLATE-owasp-agentic-review.md` (metadata, alcance, comandos, hallazgos CWE/OWASP/OpenCRE, evidencia, confianza, limitaciones).
- [ ] 3.2 Definir convención de nombre/ruta de reportes (`docs/security/reviews/YYYY-MM-DD-<scope>.md`) y regla “sin evidencia = no confirmado”.
- [ ] 3.3 Documentar disparadores en `docs/security/runbook.md` (o doc equivalente): auth/pagos/webhooks/MCP/deps/config, pre-release, auditoría periódica.

## 4. Integración OpenSpec / workflow
- [ ] 4.1 Añadir checklist de seguridad a la guía de cambios sensibles (referencia en OpenSpec workflow/skill): plays aplicables + artefacto requerido.
- [ ] 4.2 Registrar decisión/ADR si se adopta como política obligatoria para superficies sensibles.

## 5. Piloto (agentic, reproducible)
- [x] 5.1 Ejecutar piloto `sca-audit` + `secrets-scan` (scope deps/config) y guardar reporte. (`docs/security/reviews/2026-12-31-sca-secrets-pilot.md`)
- [x] 5.2 Ejecutar piloto `api-security-review` sobre `identity`/`orders`/`payments` (endpoints sensibles) y guardar reporte. (`docs/security/reviews/2026-12-31-api-pilot-identity-orders-payments.md`)
- [ ] 5.3 Ejecutar piloto `mcp-server-review` para configuración MCP/`/mcp` y guardar reporte.
- [ ] 5.4 Triar hallazgos: confirmar con evidencia, abrir follow-ups (issues/cambios OpenSpec) para críticos/altos.

## 6. Verificación
- [ ] 6.1 `pnpm verify` verde (sin regresión de harness).
- [x] 6.2 Revisar que los reportes incluyen SHA repo + SHA playbook + alcance + comandos + limitaciones.
- [ ] 6.3 Cerrar/actualizar el cambio con estado de piloto y follow-ups.