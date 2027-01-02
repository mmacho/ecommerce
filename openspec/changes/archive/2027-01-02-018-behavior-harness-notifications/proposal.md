# 018 — Behavior harness F4 (notifications BOLA + versioned read preconditions)

## Why
Notifications are a critical user-facing flow. The module already enforces owner-scoped reads/mark-read and optimistic versioning, but there is no real-chain (HTTP + JWT + DB) behavior oracle proving the negative matrix through the full stack.

## Scope
- Add a real-chain integration oracle for notifications list/unread-count/mark-read.
- Assert BOLA/no-existence-oracle on mark-read: cross-user id returns 404 and does not mutate state.
- Assert versioned-mutation preconditions on mark-read: missing/malformed/stale `If-Match` -> 428/400/412.
- Assert authentication is required (401) for the notifications surface.

## Out of scope
- Notification business/content changes.
- New endpoints or schema changes.
