# Claims Workbench

Local full-stack smoke test. No claims workflows or persistent data yet.

## Prerequisites

Verified with Temurin JDK 21.0.13, Node 24.22.1 and npm 11.19.1. The repository includes the Gradle 9.5.1 wrapper and an npm lockfile. Use the local Angular CLI through npm scripts.

## Start locally

From the repository root in one terminal run

```sh
cd backend
./gradlew bootRun
```

Spring Boot 4.1.1 provides Spring Web MVC, JPA, Validation and Actuator. H2 runs in memory and resets on shutdown. Check [backend health](http://127.0.0.1:8080/actuator/health).

From the repository root in another terminal run

```sh
cd frontend
npm ci
npm start
```

Open [Claims Workbench](http://localhost:4200). The Angular 21 Material page requests [proxied health](http://localhost:4200/actuator/health) on load and on Refresh. Expect UP. Stop the backend and refresh to check Unavailable. Restart it and refresh to recover. Stop each server with Ctrl+C.

The development proxy in frontend/proxy.conf.json forwards only the health path. A deployed build would need equivalent routing.

## Verify from the repository root

```sh
(cd backend && ./gradlew clean build)
(cd frontend && npm ci && npm run build && npm test -- --watch=false)
curl -fsS http://127.0.0.1:8080/actuator/health
curl -fsS http://localhost:4200/actuator/health
```

Run the builds before starting the servers. Run both curl commands while the servers are running. The Java test starts its own HTTP server on a random port. The Angular test mocks health responses and a network failure.

See [AI Working Journal](AI_WORKING_JOURNAL.md) for discussion notes and verification history.

## Claim models and H2 tables

Edit [the OpenAPI schema](openapi/openapi.yml) to change the shared models. Java DTOs are regenerated under backend/build/generated/models during compilation. Angular models live in frontend/src/app/generated/models so the frontend can build independently. Regenerate them after schema changes and include the resulting files with the schema change.

```sh
(cd backend && ./gradlew clean syncFrontendModels build)
(cd frontend && ./node_modules/.bin/tsc --noEmit -p tsconfig.app.json && npm run build)
```

The sync task replaces the contents of the generated models directory. Keep handwritten files elsewhere.

JPA creates adjusters, claims, payments, claim_notes and claim_activities in the in-memory H2 database on startup. Data resets on restart. Only tests populate records at this stage. The database stores INR amounts as DECIMAL(19,2) and the contract uses decimal strings. Total paid and outstanding liability are derived fields reserved for the API phase.
