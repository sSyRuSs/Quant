# Suggested Commands

## Full stack
```
docker compose up --build          # build & run Redis + backend + frontend
docker compose up redis            # start only Redis for local dev
```

## Backend
```
mvn -f backend/pom.xml spring-boot:run              # run locally
mvn -q -f backend/pom.xml -DskipTests package       # compile & package (fast)
mvn -f backend/pom.xml test                         # run tests
```

## Frontend
```
cd frontend && npm install          # install deps
cd frontend && npm run dev          # dev server on :3000
cd frontend && npm run typecheck    # tsc --noEmit
cd frontend && npm run lint         # eslint
cd frontend && npm run build        # production build
```

## Environment variables (local dev)
- `COINGLASS_API_KEY` — set in shell or `.env` (not committed)
- `SPRING_DATA_REDIS_HOST` / `SPRING_DATA_REDIS_PORT` — default localhost/6379
- `ALLOWED_ORIGINS` — default http://localhost:3000
- `NEXT_PUBLIC_API_URL` / `NEXT_PUBLIC_WS_URL` — frontend build-time
