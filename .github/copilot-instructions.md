# Quant Dashboard — Copilot Instructions

## Project

Crypto derivatives dashboard: Spring Boot 3.3.5 / Java 21 backend + Next.js 14 / TypeScript frontend, backed by Redis. See `AGENTS.md` for build commands and project layout.

## Serena Memory Workflow

Serena MCP is configured for this project. **Always follow this workflow for any coding task:**

### Before starting a task

1. Activate Serena project if not active: `mcp_serena_activate_project("Quant")`
2. Read relevant memories:
   - `session/checkpoint` — what was done in previous sessions
   - `backend/core` — backend package structure, signal types, invariants
   - `frontend/core` — frontend component structure, invariants
   - `conventions` — naming and style rules
3. Inject memory content into the subagent prompt

### Delegating to subagents

- **Coding tasks** → delegate to `Quant Fullstack Dev` subagent with full memory context injected in prompt
- **Codebase exploration** → delegate to `Explore` subagent
- **Memory operations** → handle directly in main agent (subagents cannot access Serena tools)

### After each task

1. Pick up `PENDING CHECKPOINT` from subagent reply
2. Write to Serena: `mcp_serena_write_memory` or `mcp_serena_edit_memory("session/checkpoint", ...)`
3. Update `backend/core` or `frontend/core` if new files/patterns were introduced

### Subagent prompt structure

Always prepend memory content when calling `Quant Fullstack Dev`:

```
## Context from Serena memories

### session/checkpoint
<content>

### backend/core
<content>

### frontend/core
<content>

### conventions
<content>

## Task
<actual task>
```

## Task Completion Checklist

- Backend: `mvn -q -f backend/pom.xml -DskipTests package` + `mvn -f backend/pom.xml test`
- Frontend: `npm run typecheck` + `npm run lint` + `npm run build`
