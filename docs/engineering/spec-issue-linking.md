# Specs ↔ GitHub Issues (convención)

## Objetivo
Usar **GitHub Issues** como unidad de tracking/visibilidad y **OpenSpec** como unidad de diseño/contrato de cambio. No compiten: se enlazan.

## Regla
- 1 issue por change OpenSpec activo (o 1 epic + sub-issues por fase si el cambio es grande).
- El issue lleva estado, labels, milestone y discusión.
- El spec lleva contexto técnico: proposal/spec/design/tasks y criterio de aceptación.

## Convención

### En OpenSpec (`proposal.md`)
Añadir:
- `Issue: https://github.com/mmacho/ecommerce/issues/<N>` (o `#N`)

### En GitHub Issue
- Título: `[NNN] <slug corto>` (ej. `[003] SonarQube integration (backend + frontend)`)
- Body: enlace al change (`openspec/changes/.../proposal.md`) + resumen + checklist de `tasks.md`.
- Labels recomendados: `spec`, `change`, y uno de tipo (`feature`/`bug`/`tech-debt`/`security`/`observability`/`docs`).
- PRs: `Refs #N` / `Closes #N` y referencia al change-id.

## ¿Issue = bug?
No. En GitHub "Issue" es un contenedor genérico. Se diferencia por template/label:
- Bug (problema real)
- Feature/change (trabajo planificado)
- Tech debt / refactor
- Security hardening
- Spike/investigación

## PoC (Sonar, 003)

Comando (requiere `gh` autenticado):

```bash
gh issue create --repo mmacho/ecommerce \
  --title "[003] SonarQube/SonarCloud integration (backend + frontend)" \
  --label "spec,tech-debt" \
  --body "OpenSpec: openspec/changes/2026-12-24-003-sonarqube/proposal.md

## Goal
Integrate SonarCloud/SonarQube for backend (Java/Maven, JaCoCo) and frontend (Angular/TS, Vitest LCOV).

## Tasks
- [ ] Backend Sonar config (Maven/sonar-project.properties)
- [ ] Frontend Sonar config (TS/Angular sources + LCOV)
- [ ] GitHub Actions workflow (optional scan)
- [ ] Quality Gate (new code)
- [ ] Docs / secrets setup

## Notes
- Do not lower existing coverage gates.
- Exclude generated frontend schema: apps/frontend/src/app/core/api/schema.d.ts"
```

## Automatización futura (agentic)
- Validación suave en CI/script: todo change activo no archivado debe tener `Issue:` en `proposal.md`.
- Skill/script para generar body de issue desde `proposal.md` + `tasks.md`.
