# AI Working Journal

## 2026-12-22 – Environment setup

- User requested a verified Java 21 and Angular stack before claims development, a live health placeholder, local tooling and documentation, and ongoing discussion logs.
- Assistant checked the empty checkout and local versions, generated the Gradle wrapper and Angular project, and chose Spring Boot 4.1.1 with embedded H2. The backend build and its HTTP health test passed.
- Assistant wired Angular Material to Actuator through the development proxy, added Refresh and error states, and documented startup and verification. No claims features were added.
- Verified with Java 21.0.13, Gradle 9.5.1, Node 24.22.1 and npm 11.19.1. Both direct and proxied health requests returned UP. Headless Chrome rendered UP at localhost:4200. Angular tests covered UP, HTTP 503 DOWN and network failure with mocked responses.
- npm audit --omit=dev reported zero findings. A non-forced npm audit fix left 15 moderate and one high development dependency findings, including tar via Angular CLI. Avoided forced upgrades. The production frontend build and test passed again.
- Added AGENTS.md to continue dated discussion summaries in future repository sessions.

## 2026-12-23 – Claims Workbench design review pending

- User requested discussion of entities, adjuster screens, API boundaries and timing, outstanding liability, failure handling and Angular state. Compare alternatives under the assignment time constraint and wait for approval before coding.
- Assistant proposed a single Spring Boot application, seeded claims and adjusters, one claimant and policy snapshot per claim, a versioned claim and a dated activity history. Start with a filterable queue, claim details, lifecycle changes, estimate revisions and recording payments already made. No money movement.
- Proposed one currency and outstanding equal to estimated total cost including payments less recorded payments. Derive totals on read. Reject overpayments and estimates below paid. An unpaid reserve would require a different model.
- Proposed synchronous transactional changes with version checks, duplicate request protection and activity history. Use Angular feature services, signals and RxJS with visible freshness, retry and conflict states. Defer distributed services, background jobs, stored rollups and global state management.
- Open for user review are the deadline and rubric, financial definition, workflow, payment scope and whether sample data suffices. No architecture decisions approved. Only this journal changed. No application tests run for this discussion.

## 2026-12-23 – Revised design accepted with scope changes

- User approved proceeding with the earlier design subject to a Spring Boot monolith with H2, OpenAPI YAML first, synchronous calls, the six-stage lifecycle, and filterable and sortable UI. All amounts mean INR. Outstanding liability equals estimated cost minus total paid.
- User excluded payment method processing, currency conversion, email and SMS delivery, and document or image processing. Treat documents and images as valid by default.
- Assistant retained records of payments already made solely for totals and history. No payment methods or funds transfer. Proposed OpenAPI YAML as the source for API models and contracts, with JPA persistence kept internal. Preserve transactional writes, version checks and duplicate payment record protection.
- User requested a concise revised design. Only this journal was updated. No implementation or tests in this discussion.

## 2026-12-23 – Model and table creation

- User requested shared frontend and backend models and related database tables first. Claims APIs and Angular calls follow in a separate step.
- Added eight schemas in openapi/openapi.yml and Gradle generation for Java and TypeScript. Java DTOs regenerate at compile time. Angular models are synced into source for independent builds.
- Added five JPA entities and H2 tables with foreign keys, versioned claims, INR decimals and unique payment request keys. Payment records represent completed payments. Total paid and outstanding liability remain derived fields. Only tests create sample records.
- Clean Gradle build passed all four tests including the health check, five-table round trip, zero payment rejection and duplicate key rejection. TypeScript type check, Angular production build and existing health component test passed. Generated Java compilation reported a deprecation warning. No claims endpoints or UI calls added.

## 2026-12-23 – Claims API and Angular integration

- User requested all six steps from OpenAPI endpoint definition to integrated verification, with continued journal updates.
- Defined nine operations in openapi/openapi.yml. Gradle generates the Spring interface and DTOs plus the Angular client and models. Fixed a generated import mismatch by using the generator's default model directory. The sync task owns frontend/src/app/generated.
- Added JPA repositories, transactional claim operations, workflow and exposure rules, filtered summary queries, pagination and sorting. H2 starts with 12 sample claims across all six stages and one simulated adjuster. No authentication, real payments, document processing or notifications.
- Angular now calls the generated client through the proxy. Dashboard filters and sorting persist in the URL. Details show financials, history, notes, payment records and permitted actions. Requests time out after ten seconds. Payment retries reuse the same UUID while the form stays open. Replays return the current claim without another payment.
- Gradle build passed eight tests, including four HTTP workflow tests. Two concurrent payment requests produced one success and one 409 with only one new payment and activity. Angular production build, TypeScript compilation and two Angular tests passed. Generated Java still emits a deprecation warning.
- Headless Chrome exercised pagination, filters, sorting, details, notes and payment recording through localhost:4200. Recording ₹123.45 on CLM-1003 changed outstanding from ₹75,000 to ₹74,876.55 and approved exposure from ₹6,00,000 to ₹5,99,876.55. A second browser run searched for CLM-1001 by claimant, started review, revised the estimate, rejected and closed the claim, and verified zero outstanding.
- Checked that only those two demo claims had changed, restarted the backend and verified UP through the proxy. All 12 sample claims returned at version zero, with nine active, three under review, three high priority and ₹17,25,000 outstanding. README updated. Local H2 data resets on restart.

## 2026-12-23 – Assignment scope and README deliverable

- User requested a concise README architecture, decisions and limitations section, Motor and Property claims only, and lightweight document metadata and repairer communication notes without scanning or message delivery.
- Documented the monolith, contract-first generation, H2 reset behavior, INR calculation and deferred integrations. Restricted the OpenAPI contract, generated client, persistence, sample data and dashboard to Motor and Property. Six synthetic claims of each type are seeded.
- Extended Add note with an optional repairer name and one document's name, byte size and media type. These records use existing version checks and history. File contents stay local. No scanning, download or external communication is implemented.
- Backend build and nine tests passed, including unsupported filter rejection and metadata round trip. Angular production build and two tests passed. Chrome verified six Motor results, inspected the metadata-only JSON and reloaded a saved repairer note. The running H2 demo retains that synthetic note on CLM-1001 until restart. Existing frontend/angular.json changes were left untouched.
