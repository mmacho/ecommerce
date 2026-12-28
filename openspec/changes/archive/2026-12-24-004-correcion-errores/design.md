# Diseño - Corrección de Errores Detectados

## Contexto

El harness 2026-12-24-002-harness ya integra: JaCoCo 80%, ArchUnit 2 reglas, CodeQL, Gitleaks, BootUI con diagnósticos, ForbiddenSourcePatternsTest. Este change corrige problemas activos detectados por estas herramientas.

Restricciones:
- Maven (no Gradle): los equivalents de Gradle deben traducirse a plugins de Maven.
- Formato: mantener Spotless + google-java-format.
- El repo es "agnóstico": nada puede depender de Claude Code; todo debe expresarse en AGENTS.md, .agents/skills, opencode.json y .codex/config.toml.

## Decisiones

### D1 - Corrección BootUI: beans duplicados y circulares

**Decisión**: Activar reglas `bootui.rule.duplicated.beans` y `bootui.rule.circular.dependencies` durante desarrollo; corregir beans identificados en el application context. En producción se mantienen propiedades `off` por defecto.

**Alternativas**: (1) dejar desactivadas permanentemente; (2) corregir todos los beans inmediatamente. Rechazado: (1) por dejar problemas latentes; (2) por riesgo de introducir cambios grandes sin evaluación.

**Trade-off**: Las reglas BootUI quedan activas como "linter runtime" durante desarrollo, similares a cómo un plugin de maven detecta errores en tiempo de build.

### D2 - CodeQL y Gitleaks: queries y ignores

**Decisión**: revisar reports del workflow GitHub Action y ajustar ignores/exclusions explicados en `.github/workflows/` para que no haya falsos positivos que motiven `@Disabled`.

**Alternativas**: (1) mantener ignores sin documentación; (2) corregir todo código flaggeado. Rechazado: (1) por mal práctica; (2) por riesgo de romper cambios mayores.

**Trade-off**: ajustes menores en workflows y documentación de qué problemas se ignoraron y por qué.

### D3 - JaCoCo 80%: optimización de huecos

**Decisión**: identificar clases/métodos sin cobertura y añadir tests baratos (@WebMvcTest para controladores, @DataJpaTest para repositorios, pure unit tests para reglas sin dependencias externas) hasta llegar o superar el umbral 80% de manera sostenible.

**Alternativas**: (1) mantener umbral exacto 80% sin añadir más tests; (2) subir umbral injustificadamente. Rechazado: (1) por pérdida de calidad; (2) por antinatural.

**Trade-off**: algunos tests nuevos de bajo costo que complementan la cobertura existente sin duplicar tests existentes.

### D4 - ArchUnit: revisión de reglas de capa

**Decisión**: revisar reglas ArchUnit (`domain→no web`; `web→no dominio`) contra el código actual. Si el código ha evolucionado (ej. repositorios/public que antes no lo eran), ajustar descriptivas sin debilitar la regla.

**Alternativas**: (1) mantener reglas tal cual; (2) debilitar reglas. Rechazado: (1) por mantener protección arquitectural; (2) por violar fail-closed principle.

**Trade-off**: posible pequeño ajuste en descriptivas de paquetes, pero la regla de capa se mantiene.

### D5 - ForbiddenSourcePatternsTest: validación continua

**Decisión**: verificar que el test continúe pasando (0 violaciones de System.out/err/printStackTrace en src/main/java). Si hay nuevas violaciones, corregirlas antes de cerrar el change.

**Alternativas**: (1) ignorar violaciones nuevas; (2) debilitar test. Rechazado: (1) por violar regla TDD; (2) por fail-closed.

**Trade-off**: mantenimiento menor de asegurar que no se introduzcan `System.out` en el código principal.

## Anti-vibe-coding (checklist)

- [x] Què alternativas rechazà y por què? D1-D5.
- [x] Cuál es el failure mode de cada elecciòn? Falsos positivos, build roto, coverage baja.
- [x] Què parte es simplificaciòn de aprendizaje? Revisar reports de cada herramienta.
- [x] Què parte es producciòn-ready? Tests passing + cobertura maintainida.

## Riesgos generales

| Riesgo | Mitigaciòn |
| --- | --- |
| Correción introducià nuevos bugs | Corregir uno por uno, verificar tests existentes pasen.
| Herramientas reporten falsos positivos | Documentar razon de ignore/exclusion.
| Coverage baje por debajo de 80% | Añadir tests baratos necesarios.
