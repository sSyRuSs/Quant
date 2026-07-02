# Conventions

## Frontend (TypeScript / Next.js)
- Filenames: kebab-case — `market-overview.tsx`, `use-market-stream.ts`
- Hooks: `use-` prefix
- Typed contracts in `frontend/lib/types.ts`; avoid inline `any`
- Components in `frontend/components/`, hooks in `frontend/lib/`
- App pages in `frontend/app/` (App Router)

## Backend (Java / Spring Boot)
- Package root: `com.quant.dashboard`
- Sub-packages: `config`, `controller`, `market`, `model`, `service`
- Classes: PascalCase; fields/methods: camelCase
- Services focused on a single concern (collector vs publisher split: `MetricsCollector` / `MetricsPublisher`)
- No Lombok observed — plain Java

## General
- Commit messages: concise imperative — `Add market snapshot endpoint`
- PRs: describe behavior changes, list validation commands, note new env vars, screenshots for UI changes
