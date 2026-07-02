# Repository Guidelines

## Project Structure & Module Organization

This repository is a crypto derivatives dashboard split into three runtime parts. `frontend/` is a Next.js 14 App Router app with pages in `frontend/app`, UI in `frontend/components`, stream/client utilities in `frontend/lib`, assets in `frontend/public`, and ambient types in `frontend/types`. `backend/` is a Java 21 Spring Boot service under `backend/src/main/java/com/quant/dashboard`, grouped by `config`, `controller`, `market`, `model`, and `service`. Backend config is in `backend/src/main/resources/application.yml`. The root `docker-compose.yml` runs Redis, backend, and frontend together.

## Build, Test, and Development Commands

- `docker compose up --build`: builds and runs Redis on `6379`, backend on `8080`, and frontend on `3000`.
- `docker compose up redis`: starts only Redis for manual local development.
- `mvn -f backend/pom.xml spring-boot:run`: runs the Spring Boot backend locally.
- `mvn -q -f backend/pom.xml -DskipTests package`: compiles and packages the backend quickly.
- `cd frontend && npm install`: installs frontend dependencies from `package-lock.json`.
- `cd frontend && npm run dev`: starts the Next.js dev server.
- `cd frontend && npm run typecheck && npm run lint && npm run build`: validates TypeScript, lint rules, and production build.

## Coding Style & Naming Conventions

Use TypeScript for frontend code. Follow existing kebab-case filenames for components, for example `market-overview.tsx`; hooks should use `use-` naming, for example `use-market-stream.ts`. Prefer typed contracts in `frontend/lib/types.ts` over inline `any`. Java code should use standard Spring conventions: PascalCase classes, camelCase fields/methods, package paths under `com.quant.dashboard`, and focused services for collector/publisher logic.

## Testing Guidelines

There are no first-party test suites checked in yet. For now, treat `npm run typecheck`, `npm run lint`, `npm run build`, and `mvn -f backend/pom.xml -DskipTests package` as the minimum validation set. When adding tests, place backend tests under `backend/src/test/java` and frontend tests beside the feature or in `__tests__` with `*.test.ts(x)` names.

## Commit & Pull Request Guidelines

This checkout has no existing commit history, so use concise imperative commit messages such as `Add market snapshot endpoint` or `Fix WebSocket cleanup`. Pull requests should describe changed frontend/backend behavior, list validation commands, note new environment variables, and include screenshots for visible dashboard changes.

## Security & Configuration Tips

Do not commit secrets. Use `.env.example` files as templates and keep `COINGLASS_API_KEY` local. Keep frontend public variables limited to `NEXT_PUBLIC_API_URL` and `NEXT_PUBLIC_WS_URL`; never expose server-side provider credentials through Next.js public env values.
