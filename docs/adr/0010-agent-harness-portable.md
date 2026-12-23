# ADR 0010 · Arnés agéntico portable y SDD

- Estado: Aceptado
- Fecha: 2026-12-23
- Relacionado: `AGENTS.md`, `.agents/skills`, `opencode.json`, `.codex/config.toml`, `openspec/`

## Contexto

El proyecto se construye en colaboración con agentes de IA (OpenCode, Codex, otros) y a la vez es
material de aprendizaje. Las reglas no pueden vivir en la cabeza del autor ni en la configuración
de una sola herramienta.

## Decisión

- **AGENTS.md** en la raíz (y variantes por app) como fuente única de reglas.
- **Skills** con el estándar Agent Skills en `.agents/skills/`, reutilizables por cualquier agente.
- Configuración equivalente por herramienta: `opencode.json` y `.codex/config.toml` con los mismos
  MCPs (Angular CLI, Playwright, PostgreSQL de solo lectura, Context7).
- **OpenSpec** para el ciclo de vida SDD y **ADRs** para el aprendizaje de decisiones.
- El arnés es *fail-closed*: formato, lint, límites de módulos, contrato y tests ejecutables.

## Alternativas consideradas

- **Reglas solo en el prompt del usuario**: rechazado, no son reproducibles ni revisables.
- **Reglas específicas de una herramienta**: rechazado, lock-in y deriva entre agentes.
- **Skills vendorizadas del equipo Angular**: rechazado; se instalan desde su distribución
  oficial para no quedar obsoletas. El repo mantiene su propia skill equivalente.
- **Dejar la metodología como documentación opcional**: rechazado; el harness la convierte en
  parte del flujo de trabajo.

## Consecuencias

- Positivas: cualquier agente (humano o IA) llega al repo y encuentra las mismas reglas y comandos;
  el estudiante puede leer *por qué* se decidió cada cosa.
- Compromisos: mantener tres documentos sincronizados (AGENTS, skills, configs) exige disciplina;
  los MCPs dependen de paquetes externos y pueden cambiar.
- La configuración de Postgres MCP es de solo lectura; el DSN usa una variable de entorno para la
  contraseña.

## Qué debe saber defender el estudiante

Por qué el contexto del agente es infraestructura versionada, qué es una Skill y cómo se diferencia
de un prompt suelto, y por qué el arnés determinista (tests, lint, límites) es más fiable que pedir
al agente "que lo haga bien".
