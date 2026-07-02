# Core — Crypto Quant Dashboard

Monorepo with two runtime modules and a Redis sidecar.

## Layout
- `frontend/` — Next.js 14 App Router (TypeScript). See `mem:frontend/core`.
- `backend/` — Java 21 Spring Boot 3.3.5 service. See `mem:backend/core`.
- `docker-compose.yml` — orchestrates Redis:6379, backend:8080, frontend:3000.
- `AGENTS.md` — project-wide conventions (naming, build commands, PR guidelines).

## Cross-cutting invariants
- No secrets in VCS; use env vars. Only `NEXT_PUBLIC_API_URL` / `NEXT_PUBLIC_WS_URL` may be public-facing.
- `COINGLASS_API_KEY` is server-side only; never expose through Next.js public env.
- Tech stack, commands, conventions: `mem:tech_stack`, `mem:suggested_commands`, `mem:conventions`.
