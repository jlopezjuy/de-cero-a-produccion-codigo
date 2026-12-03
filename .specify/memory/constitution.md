# DentalTurnos Constitution

## Core Principles

### I. Test First, Seen Failing (NON-NEGOTIABLE)
Every behavior change starts with a test that is run and seen to fail for the right reason before any production code is written. A test that has never failed proves nothing. Each rule in a spec has at least one test that names it, and the tests assert every observable effect (response, status code, persisted data), not only the happy path.

### II. Rules Live in the Service Layer and Are Enforced Twice When Data Is at Stake
Business rules are code in `service/`, not in controllers and not in the generated CRUD. A rule that protects data integrity (for example, no overlapping appointments) is also enforced by the database, so a concurrent request or a bypassed service cannot break it. The service reports a database rejection as the same domain error.

### III. Generated Code Is Never Regenerated Over Hand-Written Code
The JDL describes structure only. The generator is never run with `--force` or over this tree. A schema change is a new Liquibase changeset; an existing changeset is never edited.

### IV. Security by Default, Time in UTC
Access rules are URL matchers in `SecurityConfiguration`, so they run before request bodies are validated. Management endpoints are for `ROLE_ADMIN`; `/api/me/**` is for `ROLE_PATIENT`. The API exchanges UTC instants; the clinic's zone (UTC-3) is applied only at the edges (screens).

### V. Report Only What Was Observed
A task is done when its tests, the full build and, where it applies, a run against the real API have produced output that was read. Anything not run is reported as not run. No secrets in the repository: only `.env.example`.

## Technology Constraints

- Backend: JHipster 9.4 output (Spring Boot 4.1, Java 21, PostgreSQL, Liquibase, JWT, MapStruct DTOs, no generated client). The backend is built and tested with `./mvnw verify` from `dentalturnos/backend`, which needs Docker (Testcontainers) and a repository path without spaces.
- Clients are separate projects: Angular in `dentalturnos/web`, Flutter in `dentalturnos/mobile`. They call the API; they do not generate backend code.
- No new infrastructure (queues, caches, extra services) unless a spec shows a requirement that cannot be met without it.

## Development Workflow

- A feature is specified in `specs/NNN-name/` (spec, plan, tasks) before code; the code and tests follow the tasks in order.
- Commits are small, conventional, and keep tests and docs with the behavior they cover. No attribution lines.
- Code, identifiers, comments and messages are in English.

## Governance

This constitution overrides other practices in the repository. Amendments are made in a pull request or commit that states the reason, bumps the version (MAJOR: a principle removed or redefined; MINOR: a principle or section added; PATCH: wording) and updates any spec or plan that no longer complies. A plan must state how it complies with each principle before implementation starts; a violation needs a written justification in the plan's complexity table.

**Version**: 1.0.0 | **Ratified**: 2026-12-03 | **Last Amended**: 2026-12-03
