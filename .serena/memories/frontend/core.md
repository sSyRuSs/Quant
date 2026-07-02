# Frontend Core

Next.js 14 App Router app at `frontend/`.

## Structure
- `app/` — pages & layout (App Router); `app/page.tsx` is the dashboard root
- `components/` — `controls-panel.tsx`, `market-overview.tsx`, `metric-card.tsx`, `signals-panel.tsx`, `correlation-heatmap.tsx`, `regime-badge.tsx`, `liquidation-heatmap.tsx`, `divergence-panel.tsx`
- `lib/` — `types.ts` (shared typed contracts), `use-market-stream.ts` (WebSocket hook), `sample-data.ts`
- `types/stomp.d.ts` — ambient type declarations for StompJS
- `public/` — static assets
- `next.config.mjs`, `tailwind.config.ts`, `tsconfig.json`, `postcss.config.js`

## Key invariants
- WebSocket connection uses STOMP over SockJS (`NEXT_PUBLIC_WS_URL/ws`)
- API base URL via `NEXT_PUBLIC_API_URL` (must be set at build time for Docker)
- All shared types live in `lib/types.ts` — do not duplicate inline
