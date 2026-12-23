---
name: angular-modern-feature
description: Add a modern Angular 22 feature in this frontend. Use when creating components, routes, forms or API services, especially with signals, OnPush, httpResource, Signal Forms and the generated OpenAPI types.
---

# Angular modern feature

## Before writing code

- Check the official context: <https://angular.dev/llms.txt>.
- Use the Angular MCP server for CLI/schematic questions: `npx @angular/cli mcp`.
- Generate instead of hand-writing boilerplate when possible:
  `pnpm --filter frontend exec ng generate component features/<name>/<name> --change-detection=OnPush --style=css`.

## Component rules

```ts
@Component({
  selector: 'app-x-page',
  imports: [/* only what the template uses */],
  templateUrl: './x-page.html',
  styleUrl: './x-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class XPage {
  private readonly http = inject(HttpClient);
  protected readonly items = httpResource<ItemPage>(() => apiUrl(`/api/items?page=${this.page()}`));
}
```

- Standalone only (Angular 22 default), `OnPush` always.
- `signal` for state, `computed` for derivations, `effect` only for external side effects.
- Reactive GETs through `httpResource` / `resource`; writes through services with `HttpClient`.
- `@if` / `@for (x of xs; track x.id)` / `@switch`; no `*ngIf` in new code.
- `inject()` in field initializers; no constructors just to inject.
- `input()` / `output()` signal APIs for component IO.
- Templates: `data-testid` on interactive and asserted elements; semantic HTML; `aria-live` for
  async status; labels for every input.

## Forms (Signal Forms)

```ts
model = signal({ email: '', password: '' });
form = form(this.model, (path) => {
  required(path.email);
  email(path.email);
  minLength(path.password, 8);
});
```

```html
<form (submit)="submit($event)">
  <input [formField]="form.email" />
  @if (form.email().touched() && form.email().invalid()) { <p class="error-text">…</p> }
</form>
```

Run the action only after validation with `await submit(this.form, async () => { … })`.

## API types

- `src/app/core/api/schema.d.ts` is generated: never edit it.
- Add aliases in `src/app/core/api/models.ts`.
- Regenerate after backend contract changes: `pnpm --filter frontend gen:api`.
- CI checks drift with `scripts/check-openapi-drift.mjs`.

## Quality gates

```
pnpm --filter frontend lint
pnpm --filter frontend typecheck
pnpm --filter frontend exec ng test --watch=false
pnpm --filter frontend build      # strict budgets
```

No `any`, no disabled ESLint rule, no budget raise. Prefer lazy routes for new pages.
