---
name: frontend-angular-feature
description: Build or refactor Angular 22 frontend features in this repo. Use when creating components, routes, Signal Forms, signals/resources/httpResource services, wiring generated OpenAPI types, or styling/maquetación/a11y work in the Angular app.
---

# Angular 22 feature (ShopStack)

## Official baseline (source of truth)
- Angular AI/dev workflow: https://angular.dev/ai/develop-with-ai
- Angular best-practices context (use as LLM baseline): https://angular.dev/assets/context/best-practices.md
- Angular full context: https://angular.dev/llms.txt and https://angular.dev/llms-full.txt
- Angular agent skills (official): https://angular.dev/ai/agent-skills (`angular-developer`, `angular-new-app`) — install with `npx skills add https://github.com/angular/skills` when useful.
- Angular CLI MCP server (official): https://angular.dev/ai/mcp
- Style guide: https://angular.dev/style-guide | Accessibility: https://angular.dev/best-practices/a11y | Security: https://angular.dev/best-practices/security

Repo rules (AGENTS.md) take priority when there is a conflict.

## Agentic tooling in this repo
- **Angular CLI MCP is configured** in `.opencode/opencode.json` and `.codex/config.toml` (`npx -y @angular/cli mcp`). Use it for schematics, CLI options, docs/search, and modern Angular guidance instead of guessing.
- Use `angular.dev` docs / best-practices.md as the canonical prompt context. No separate Angular/Vitest "official agent skill" is vendored in-repo beyond this skill.

## Component rules (Angular 22+)
```ts
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { apiUrl } from '../../core/api/api.config';

@Component({
  selector: 'app-x-page',
  imports: [/* only what the template uses */],
  templateUrl: './x-page.html',
  styleUrl: './x-page.css',
  // Angular 22+: OnPush is default; do not set explicitly. Never use Default.
})
export class XPage {
  private readonly http = inject(HttpClient);
  protected readonly page = signal(0);
  protected readonly items = httpResource<ItemPage>(() => apiUrl(`/api/items?page=${this.page()}`));
}
```
- Standalone only; **do not** write `standalone: true` (default in Angular 20+).
- OnPush is default in Angular 22+; **do not set** `changeDetection` explicitly. Never opt into `Default`.
- Signals for local state; `computed()` for derived state; `effect()` only for real side effects.
- `linkedSignal()` for derived state that must remain writable/synchronized.
- `input()`/`output()`/`model()` functions (not decorators). `inject()` in field initializers.
- Native control flow (`@if`, `@for`, `@switch`); never `*ngIf/*ngFor/*ngSwitch` in new code.
- No `ngClass`/`ngStyle`; use `class`/`style` bindings. No `@HostBinding`/`@HostListener`; use `host` object.
- Use `NgOptimizedImage` for static images (not inline base64).
- Small, single-responsibility components. Prefer lazy routes for new pages.

## Data / API contract
- Reactive GETs: `httpResource` / `resource`. One-shot writes: `HttpClient` in a service.
- `src/app/core/api/schema.d.ts` is generated — never edit it. Add aliases in `src/app/core/api/models.ts`.
- After backend contract changes: regenerate `apps/backend/openapi.json` (backend flow) then `pnpm --filter frontend gen:api`. Keep OpenAPI drift green.

## Forms (Signal Forms preferred)
```ts
import { form, required, email, minLength, FormField, submit } from '@angular/forms/signals';

protected readonly model = signal({ email: '', password: '' });
protected readonly f = form(this.model, (p) => {
  required(p.email); email(p.email); minLength(p.password, 8);
});

async save(event: Event) {
  event.preventDefault();
  await submit(this.f, async () => { /* call service */ });
}
```
```html
<form (submit)="save($event)" novalidate>
  <label for="email">Email</label>
  <input id="email" [formField]="f.email" />
  @if (f.email().touched() && f.email().invalid()) { <p class="error-text">Email inválido</p> }
  <button type="submit">Save</button>
</form>
```
- Use Signal Forms for new forms. For legacy cases, prefer Reactive Forms over template-driven.
- Validate on submit; show clear field/global errors; keep `data-testid` stable.

## Styles / maquetación / UX / a11y (repo-grounded)
- **Design system:** reuse existing tokens/classes in `apps/frontend/src/styles.css` (`:root` vars, `.btn`, `.card`, `.state`, `.page-head`, `.row/.stack`, `.error-text`, etc.). Do not introduce a new palette/component system ad hoc.
- **Maquetación:** semantic HTML (`main/nav/section/header/form/button`), responsive layout (flex/grid), avoid fixed widths that break mobile; keep density/readability.
- **A11y (mandatory):** WCAG AA mindset + AXE-clean. Labels for inputs, visible focus (`:focus-visible` already styled), keyboard operable controls, `aria-live` for async status/errors, no color-only meaning, `alt`/`aria-label` where needed.
- **State UI:** every async view handles loading/empty/error/success; use `.state`/`.state.error`; disable submit during in-flight.
- **Motion/content:** subtle, purposeful; respect clarity over decoration.
- **Design-agent options (optional, when doing visual redesign):** you may use design-oriented skills/tools (e.g. `frontend-design`, UI/UX Pro Max, Impeccable) for ideation, but output must follow this repo's Angular/a11y/budget/token conventions. No external skill overrides repo rules. Angular official UI building blocks when needed: Angular Aria/CDK/Material (only if justified).

## Quality gates
```bash
pnpm --filter frontend lint
pnpm --filter frontend typecheck
pnpm --filter frontend exec ng test --watch=false
pnpm --filter frontend build   # strict budgets
```
No `any`, no disabled ESLint rule, no budget raise. Keep generated OpenAPI types in sync.
