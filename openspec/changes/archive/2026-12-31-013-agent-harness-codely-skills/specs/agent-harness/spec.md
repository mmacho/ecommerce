# Delta de especificación: agent-harness

## ADDED Requirements

### Requirement: Skills de workflow Codely adaptadas
El repositorio DEBE exponer las skills `workflow-git-commit`, `workflow-create-rule`, `workflow-deterministify`, `workflow-create-plan`, `workflow-implement-plan-phase` y `workflow-create-pull-request` en `.agents/skills/`, cada una con `SKILL.md` cuyo frontmatter tenga `name` igual al nombre de carpeta y `description` que indique qué hace y cuándo usarla.

#### Scenario: Validación de skills
- WHEN se ejecuta `node scripts/check-agent-skills.mjs`
- THEN el validador pasa sin errores para las 6 skills nuevas
- AND cada skill mantiene la convención de nombre `workflow-*` del repositorio

### Requirement: Commit convencional con co-autoría de agente
La skill `workflow-git-commit` DEBE producir un mensaje Conventional Commit y DEBE añadir un trailer `Co-Authored-By` con herramienta, modelo, versión y esfuerzo de razonamiento cuando un agente haya participado en el cambio.

#### Scenario: Commit con participación de agente
- WHEN el usuario pide commitear cambios realizados con ayuda de un agente
- THEN la skill propone/usa un mensaje `type(scope): summary` coherente con el diff
- AND el mensaje incluye `Co-Authored-By: {tool} - {model.name} {model.version} ({model.reasoning_effort}) <{tooling_email}>`
- AND no incluye archivos no relacionados en el commit

#### Scenario: Commit sin body innecesario
- WHEN el cambio es pequeño y el título es suficiente
- THEN la skill no añade un body artificial

### Requirement: Correcciones convertidas en reglas deterministas
Las skills `workflow-create-rule` y `workflow-deterministify` DEBEN priorizar mecanismos deterministas ya presentes en el repo (formatter/lint/reglas/checks/tests/scripts) y NO DEBEN debilitar gates ni ampliar baselines para ocultar violaciones existentes.

#### Scenario: Convención automatizable
- WHEN una convención puede comprobarse de forma exacta con tooling existente
- THEN la skill propone/define una regla o check determinista
- AND exige evidencia red->green antes de darla por válida

#### Scenario: Convención no automatizable
- WHEN una convención requiere juicio humano y no puede verificarse con exactitud
- THEN la skill no inventa una regla heurística frágil
- AND registra la convención como doc mínimo con la razón de no automatización

### Requirement: Ejecución por fases con una sola fuente de verdad
La skill `workflow-implement-plan-phase` DEBE ejecutar solo la siguiente fase/tarea pendiente y DEBE detenerse para revisión; NO DEBE hacer commit ni push automáticamente.

#### Scenario: Cambio no trivial con OpenSpec activo
- WHEN existe un cambio OpenSpec activo con `tasks.md` y tareas pendientes
- THEN la skill implementa solo la siguiente fase/tarea verificable de ese `tasks.md`
- AND actualiza el estado de tareas y no continúa con la siguiente fase sin confirmación

#### Scenario: Trabajo pequeño no OpenSpec
- WHEN el trabajo es pequeño y explícitamente no requiere OpenSpec
- THEN la skill puede ejecutar una fase desde `.agents/plans/`
- AND si detecta que el trabajo cruza contrato API, DB/Flyway, seguridad, límites de módulo o comportamiento no trivial, DEBE indicar que se escale a OpenSpec

### Requirement: Pull request con evidencia y rollback
La skill `workflow-create-pull-request` y la plantilla de PR DEBEN exigir verificación honesta y DEBEN incluir secciones para evidencia y riesgo/rollback cuando aplique.

#### Scenario: Cambio con impacto visual o arquitectónico
- WHEN el cambio afecta UI, flujo o arquitectura
- THEN la PR incluye evidencia before/after o diagrama según corresponda
- AND la verificación lista comandos ejecutados y lo no comprobado

#### Scenario: Cambio interno sin evidencia visual
- WHEN el cambio no tiene impacto visual ni arquitectónico observable
- THEN la PR puede marcar evidencia como N/A
- AND mantiene riesgo/rollback y verificación explícitos

### Requirement: Consistencia de configuración agéntica
Los índices y guías agénticas del repo DEBEN reflejar las nuevas skills y su routing.

#### Scenario: Documentación agéntica consistente
- WHEN se incorporan las skills nuevas
- THEN `.agents/skills/README.md`, `docs/engineering/agentic-config.md` y `AGENTS.md` mencionan las skills nuevas sin duplicar la política fuente
- AND `pnpm verify` permanece verde en el árbol final
