# Task Completion Checklist

Run these before marking a task done:

### Frontend changes
```
cd frontend && npm run typecheck
cd frontend && npm run lint
cd frontend && npm run build
```

### Backend changes
```
mvn -q -f backend/pom.xml -DskipTests package
mvn -f backend/pom.xml test
```

### Full validation (both)
Run both frontend and backend checks above.
