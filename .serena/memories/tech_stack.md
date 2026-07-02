# Tech Stack

## Frontend
- Next.js 14 (App Router), React 18, TypeScript 5.7
- Tailwind CSS 3.4, PostCSS, Autoprefixer
- UI libs: lucide-react, recharts, clsx
- WebSocket: @stomp/stompjs 7, sockjs-client 1.6
- Linting: eslint + eslint-config-next

## Backend
- Java 21, Spring Boot 3.3.5 (parent BOM)
- Spring starters: web, webflux, websocket, data-redis, actuator
- Resilience4j 2.2.0 (spring-boot3)
- Build: Maven (spring-boot-maven-plugin)
- Artifact: `crypto-quant-dashboard-0.1.0.jar`

## Infrastructure
- Redis 7-alpine (appendonly persistence, healthcheck)
- Docker Compose v2 for full stack
