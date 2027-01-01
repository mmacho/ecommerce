# Tasks: 013 Agent Harness (skills Codely adaptadas)

## 1. OpenSpec / baseline

- [x] 1.1 Crear `proposal.md`, `design.md`, `specs/agent-harness/spec.md` y `tasks.md` del cambio.
- [ ] 1.2 Revisar wording DEBE/escenarios y confirmar alcance (sin hooks/export/GitLab variants/ASD-STE100).

## 2. Skills de workflow (nÃºcleo)

- [x] 2.1 Crear `.agents/skills/workflow-git-commit/SKILL.md` + `references/commit-messages.md` (Conventional Commit + Co-Authored-By).
- [x] 2.2 Crear `.agents/skills/workflow-create-rule/SKILL.md` (+ referencias mÃ­nimas) adaptada a toolchain ShopStack.
- [x] 2.3 Crear `.agents/skills/workflow-deterministify/SKILL.md` + referencias (`docs/patterns/new-tool/ask/report`) adaptadas.
- [x] 2.4 Crear `.agents/skills/workflow-create-plan/SKILL.md` + `references/plan-guidelines.md` (solo no-OpenSpec).
- [x] 2.5 Crear `.agents/skills/workflow-implement-plan-phase/SKILL.md` (+ referencia compartida) con soporte OpenSpec `tasks.md` + `.agents/plans` y stop por fase.
- [x] 2.6 Crear `.agents/skills/workflow-create-pull-request/SKILL.md` + referencias (evidencia/rollback, sin ASD-STE100).

## 3. IntegraciÃ³n repo (consistencia)

- [x] 3.1 Actualizar `.agents/skills/README.md` con las 6 skills nuevas.
- [x] 3.2 Actualizar `docs/engineering/agentic-config.md` (routing + reglas RPI/OpenSpec-first + commit/PR).
- [x] 3.3 Actualizar `AGENTS.md` de forma mÃ­nima (referencias a skills, sin duplicar polÃ­tica).
- [x] 3.4 Actualizar `.github/pull_request_template.md` y `REVIEW.md` con evidencia/verificaciÃ³n honesta/rollback/deploy steps.
- [x] 3.5 Actualizar `evals/agentic/golden-tasks.json` con 1-2 golden tasks del cambio.

## 4. VerificaciÃ³n

- [x] 4.1 `node scripts/check-agent-skills.mjs` pasa.
- [x] 4.2 `node scripts/check-agentic-config.mjs` pasa.
- [x] 4.3 `pnpm verify` pasa (exit 0) en Ã¡rbol final. (Nota: se re-ejecutaron checks agÃ©nticos tras editar README; el cambio post-verify fue solo docs README).
- [x] 4.4 Smoke manual: flujo por fases aplicado en esta sesiÃ³n (fase 2 y 3 ejecutadas una a una, `tasks.md` actualizado solo con Ã­tems completados, sin commit/push automÃ¡tico); skills validadas por script.

## 5. Cierre

- [x] 5.1 Registrar resultado pass/fail de 1-2 golden tasks revisadas. (AG-010 PASS: `workflow-git-commit` define Conventional Commit + Co-Authored-By + no cambios no relacionados. AG-011 PASS: se ejecutÃ³ una fase por vez sobre OpenSpec `tasks.md`, sin commit/push automÃ¡tico, con reporte honesto).
- [x] 5.2 Actualizar estado final de tareas y preparar PR con evidencia/rollback. (PR #42, merged, CI verde).
- [ ] 5.3 Archivar cambio cuando estÃ© implementado y verificado.
