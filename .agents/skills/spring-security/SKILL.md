---
name: spring-security
description: Apply and review Spring Security in this repo (stateless JWT resource server). Use when changing auth, roles, endpoint authorization, CORS, or /mcp security; when adding protected endpoints; or when writing 401/403/ownership tests.
---

# Spring Security (ShopStack)

## Invariants (do not weaken)
- Stateless JWT resource server; sessions disabled.
- `csrf().disable()` is allowed only because auth is stateless JWT (no cookie session auth).
- Only explicit public endpoints are `permitAll` (auth, public catalog reads, actuator health, swagger). Everything else authenticated by default.
- `/mcp` must require authentication when MCP is enabled; MCP stays disabled by default.

## When changing endpoints
1. Decide access: public / authenticated / role-based (`hasRole('ADMIN')`).
2. Add controller/service guard as needed (ownership checks in service).
3. Update security config allowlist only when intentionally public.
4. Add tests: unauthenticated -> 401, wrong user -> 403/404 (resource must not change), admin-only -> 403 for normal user.

## Patterns
- Principal: `CurrentUser` / JWT subject; never trust user IDs from request body for ownership.
- Errors: throw `ApiException.Forbidden/NotFound`; return RFC9457 ProblemDetail via global handler.
- MCP: keep tools read-only and behind auth.

## Checklist
`[ ] endpoint classified  [ ] allowlist minimal  [ ] ownership enforced  [ ] 401/403 tests  [ ] no secrets logged`
