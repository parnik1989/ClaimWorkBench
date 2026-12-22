# AI Working Journal

## 2026-12-22 – Environment setup

- User requested a verified Java 21 and Angular stack before claims development, a live health placeholder, local tooling and documentation, and ongoing discussion logs.
- Assistant checked the empty checkout and local versions, generated the Gradle wrapper and Angular project, and chose Spring Boot 4.1.1 with embedded H2. The backend build and its HTTP health test passed.
- Assistant wired Angular Material to Actuator through the development proxy, added Refresh and error states, and documented startup and verification. No claims features were added.
- Verified with Java 21.0.13, Gradle 9.5.1, Node 24.22.1 and npm 11.19.1. Both direct and proxied health requests returned UP. Headless Chrome rendered UP at localhost:4200. Angular tests covered UP, HTTP 503 DOWN and network failure with mocked responses.
- npm audit --omit=dev reported zero findings. A non-forced npm audit fix left 15 moderate and one high development dependency findings, including tar via Angular CLI. Avoided forced upgrades. The production frontend build and test passed again.
- Added AGENTS.md to continue dated discussion summaries in future repository sessions.
