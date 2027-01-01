# Proposal: 013 Agent Harness (skills Codely adaptadas)

## Why

ShopStack ya tiene un harness sólido (AGENTS, OpenSpec, skills de stack, gates CI/`pnpm verify`), pero le faltan piezas operativas que en el harness de Codely están bien resueltas: estandarizar commits (Conventional Commit + co-autoría de agente/modelo), crear PRs con evidencia/rollback verificable, convertir correcciones repetidas en reglas deterministas y ejecutar trabajo en fases pequeñas con punto de parada.

El objetivo es incorporar ese patrón **sin sustituir** el harness actual: OpenSpec sigue siendo la fuente de verdad para cambios no triviales; las skills nuevas son delta de workflow/harness, adaptadas a las convenciones y toolchain de ShopStack.

## What Changes

- Añadir 6 skills de workflow (formato Agent Skills, nombres `workflow-*`):
  - `workflow-git-commit`: commit Conventional Commit + body cuando aporta contexto + trailer `Co-Authored-By` (herramienta/modelo/versión/esfuerzo).
  - `workflow-create-rule`: convertir una corrección/convenio en regla determinista (o doc mínimo con justificación cuando no sea automatizable).
  - `workflow-deterministify`: auditar convenciones escritas y patrones de código para imponer los deterministas (lint/test/script) con baseline que solo se reduce.
  - `workflow-create-plan`: plan ligero por fases (vertical slices) solo para trabajo pequeño no-OpenSpec.
  - `workflow-implement-plan-phase`: ejecutar **una sola fase** y parar para revisión; soporta `tasks.md` de OpenSpec (prioridad) y planes `.agents/plans` (solo no-OpenSpec).
  - `workflow-create-pull-request`: PR con evidencia, verificación honesta y rollback/deploy steps cuando aplique, alineada con `REVIEW.md`/`pr-watch`.
- Actualizar índice/routing de skills y docs de configuración agéntica (`.agents/skills/README.md`, `docs/engineering/agentic-config.md`, `AGENTS.md` mínimo).
- Actualizar `.github/pull_request_template.md` y `REVIEW.md` con evidencia/rollback/verificación real (estilo Codely adaptado).
- Registrar 1-2 golden tasks en `evals/agentic/golden-tasks.json` por el cambio de harness.

## Capabilities

- `agent-harness`: workflow agéntico determinista para commits, reglas, planificación por fases y PRs.

## Impact

- Capa agéntica/docs únicamente: `.agents/skills/`, `openspec/changes/...`, `AGENTS.md`, `docs/engineering/agentic-config.md`, `REVIEW.md`, `.github/pull_request_template.md`, `.github/copilot-instructions.md` (solo si hace falta), `evals/agentic/golden-tasks.json`.
- Sin cambios de runtime/backend/frontend/DB/CI gates funcionales.
- Riesgo principal: `workflow-deterministify` puede generar cambios grandes; se mitiga con ejecución por área, baseline y red->green.

## Out of scope

- Reemplazar OpenSpec por planes `.agents/plans` para features no triviales.
- Hooks/plugins/export/marketplace cross-agent (Claude/Cursor/OpenCode packaging).
- Variantes `*-github/*-gitlab` para issues/subissues.
- `openspec-create-spec-from-code` y schema `codely-spec-plan`.
- ASD-STE100 como requisito de PR en este repo.
- Cambiar gates CI existentes o debilitar reglas de calidad/seguridad.
