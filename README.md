# Claims Workbench

A local workbench for 12 synthetic Motor and Property claims with one simulated adjuster. Use sample data only.

## Architecture, decisions and limitations

- **Spring Boot monolith.** One backend keeps synchronous workflow changes, payment records and activity history in a single database transaction. Claim versions prevent stale writes.
- **Contract-first API.** [OpenAPI YAML](openapi/openapi.yml) defines the Spring interfaces, Java DTOs and Angular client. Generate both sides from this contract to keep requests and responses aligned.
- **In-memory H2.** The demo starts without a separate database. Restarting the backend discards all edits and restores six Motor and six Property claims.
- **INR only.** Outstanding liability equals estimated cost minus recorded payments. No currency conversion or funds transfer occurs.
- **Deferred integrations.** Notes can log repairer conversations and one document’s name, size and media type per note. File contents stay on the device. There is no upload, retrieval, scanning, image processing, email or SMS delivery. Authentication and external payment processing are out of scope.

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

Open [Claims Workbench](http://localhost:4200). The header checks [backend health](http://localhost:4200/actuator/health). The Angular development proxy routes both /actuator/health and /api/** to Spring Boot. Stop each server with Ctrl+C.

## Try the workflow

1. A fresh dashboard shows nine active claims and ₹17,25,000 outstanding. Search by claimant, policy or claim number. Use column headings to sort. Summary cards cover all filtered results across pages.
2. Open CLM-1003. The estimate is ₹1,00,000 and the recorded payments total ₹25,000. Record an already completed payment of ₹123.45 with a date and reference. Expect ₹74,876.55 outstanding. Return to the dashboard to check the exposure change.
3. Open CLM-1001, start review, revise its estimate with a reason and approve or reject it. Rejection releases the estimate. Approved claims can settle once fully paid. Closed claims are read-only.
4. On an active claim, choose **Add note**. Record the conversation, optionally enter the repairer name and select a document. Confirm and check the note for the recorded metadata. This does not contact the repairer.
5. To see a conflict, open the same editable claim in two tabs. Add a note in one, then submit a change in the other. Refresh and review the latest figures before resubmitting.

## API

See [OpenAPI](openapi/openapi.yml) for request and response schemas. All operations are synchronous. The dashboard accepts search, status, priority, claimType, sort, page (zero-based) and size (1–100).

| Method | Path relative to /api/v1/claims | Purpose |
|---|---|---|
| GET | (base) | Filtered queue and summary |
| GET | /{id} | Detail and allowed actions |
| POST | /{id}/transitions | Change lifecycle stage |
| PATCH | /{id}/estimate | Revise expected total cost |
| GET, POST | /{id}/payments | List or record completed payments |
| GET, POST | /{id}/notes | Read or add notes |
| GET | /{id}/activities | Review history |

Every write supplies the claim version and returns the updated claim. A stale version returns 409. Invalid business actions return 422. Supply a UUID Idempotency-Key header on payment submissions. Reuse it for the same payment after an uncertain outcome. A matching replay returns the current claim without recording a second payment. The browser retains the key while the same form remains open. Check history before starting a new form after a timeout.

## Verify from the repository root

```sh
(cd backend && ./gradlew clean build)
(cd frontend && npm ci && npm run build && npm test -- --watch=false)
curl -fsS http://127.0.0.1:8080/actuator/health
curl -fsS http://localhost:4200/actuator/health
```

Run the builds before starting the servers. Run both curl commands while the servers are running. The Java test starts its own HTTP server on a random port. Angular tests mock health and payment requests, including retry and conflict handling. The backend HTTP tests cover dashboard queries, lifecycle rules, concurrency and payment replay.

See [AI Working Journal](AI_WORKING_JOURNAL.md) for discussion notes and verification history.

## Claim models and H2 tables

Edit [the OpenAPI schema](openapi/openapi.yml) to change the shared models. Java interfaces and DTOs are regenerated under backend/build/generated/models during compilation. The Angular client and models live in frontend/src/app/generated so the frontend can build independently. Regenerate them after schema changes and include the resulting files with the schema change.

```sh
(cd backend && ./gradlew clean syncFrontendModels build)
(cd frontend && ./node_modules/.bin/tsc --noEmit -p tsconfig.app.json && npm run build)
```

The sync task replaces the contents of the frontend/src/app/generated directory. Keep handwritten files elsewhere.

JPA creates adjusters, claims, payments, claim_notes and claim_activities in the in-memory H2 database on startup. Data resets on restart. Startup loads synthetic records. The database stores INR amounts as DECIMAL(19,2) and the contract uses decimal strings. Total paid is summed from payment records. Outstanding liability equals estimated cost minus total paid.
