# Design: 013 Agent Harness (skills Codely adaptadas)

## Context

El repo ya tiene harness de producto: spec-first (OpenSpec), AGENTS por scope, skills de stack, validadores (`check-agent-skills.mjs`, `check-agentic-config.mjs`), gate único `pnpm verify` y CI. El análisis comparativo con CodelyTV/agent-harness identificó huecos operativos (commit/PR/RPI/regla determinista) con alto encaje y bajo riesgo si se adaptan al contexto.

Restricciones: no debilitar gates; no duplicar políticas; skills con frontmatter válido (name=carpeta, description what+when); idioma operativo en inglés dentro de skills/AGENTS operativos; specs OpenSpec en español con DEBE.

## Decision

Adoptar un **cherry-pick adaptado** de Codely como skills `workflow-*` de ShopStack, manteniendo AGENTS/OpenSpec/gates como fuente de verdad.

### Diseño por pieza

- **`workflow-git-commit`**: Conventional Commit; body solo cuando aporta contexto; trailer `Co-Authored-By: {tool} - {model.name} {model.version} ({model.reasoning_effort}) <{tooling_email}>`. No incluye cambios no relacionados; no hace push.
- **`workflow-create-rule`**: una convención -> regla determinista exacta (o doc mínimo con “Not enforced: ...”). Prioriza mecanismos existentes (type/formatter/lint rule/custom rule/ArchUnit/test/script). Baseline solo se reduce.
- **`workflow-deterministify`**: modo docs/patrones/mixto por área. Requiere evidencia (red->green). No big-bang: una convención/área por lote, commits pequeños.
- **`workflow-create-plan`**: solo para trabajo pequeño no-OpenSpec; vertical slices; fase 1 con feedback temprano; contratos públicos explícitos.
- **`workflow-implement-plan-phase`**: una fase por invocación; nunca commit automático. Fuente: (1) plan indicado, (2) `openspec/changes/<activo>/tasks.md`, (3) `.agents/plans/*`. Si el cambio es no trivial y no hay OpenSpec, escala a OpenSpec.
- **`workflow-create-pull-request`**: evidencia before/after cuando aplica (UI/flujo/arquitectura), verificación honesta (comandos reales + lo no comprobado), riesgo/rollback/deploy steps. Sin ASD-STE100 ni asignación/labels automáticos.

## Alternatives Rejected

- **Reemplazar el harness por Codely completo**: perdería reglas de stack (Spring Modulith/Angular/DB/seguridad), gates y scripts propios. Rechazado por regresión de especificidad.
- **No crear skills, solo documentar en AGENTS**: menor reutilización/activación; sigue dependiendo de memoria del agente. Rechazado.
- **RPI paralelo a OpenSpec para todo**: duplica fuente de verdad y rompe trazabilidad spec/design/archive. Rechazado.
- **Adoptar ASD-STE100/labels/agentes automáticos**: fricción y choque con política de idioma/operativa actual. Rechazado.

## Trade-offs

- (+) Más consistencia operativa (commits, PRs, fases, reglas deterministas).
- (+) Bajo coste: docs/skills, sin tocar runtime.
- (-) Más superficie de mantenimiento en `.agents/skills/`.
- (-) `deterministify` exige disciplina para no generar PRs masivos.

Mitigación: convención `workflow-*`, validadores existentes, skills cortas (progressive disclosure/references), ejecución por área.

## Failure Mode

- Un agente aplica `deterministify` de forma masiva y rompe el flujo: se mitiga con alcance por área, baseline, red-green y confirmación de usuario.
- Un agente usa RPI para una feature no trivial saltando OpenSpec: se mitiga con guardrail explícito en la skill y en AGENTS.
- Co-author incorrecto/ruidoso: se mitiga con formato fijo y regla “solo cuando el agente participó”.

## Observability / Operación

- Commits: trailer Co-Authored-By consistente permite analítica (`git log`).
- PRs: template obliga evidencia/verificación/rollback.
- Config agéntica: `check-agent-skills.mjs` y `check-agentic-config.mjs` siguen verdes.
- Evals: golden tasks cubren commit con co-author y ejecución de una fase OpenSpec sin commit automático.
