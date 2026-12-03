# AGENTS.md — DentalTurnos

Read this before touching code. It is the minimum context an agent needs; everything else is in the repo.

## Layout
- `dentalturnos/backend` — Spring Boot (JHipster 9.4 output, no client). `jdl/dentalturnos.jdl` is the data model.
- `dentalturnos/web` — Angular, `dentalturnos/mobile` — Flutter (FVM 3.50.0). Both are separate projects.

## Hard rules
- **Never run `jhipster` with `--force` or regenerate the app or an entity over this tree.** The backend has hand-written code the generator does not know about (role rules in `SecurityConfiguration`, the 24 h cancel rule, overlap handling, UTC settings) and a regeneration deletes it.
- **Never edit a Liquibase changeset that already exists.** Schema changes are a new changeset file, included in `master.xml` at the `jhipster-needle-liquibase-add-changelog` needle.
- No secrets in the repo. Only `.env.example`.
- Time: the API speaks UTC instants; the clinic zone (UTC-3) is applied at the edges.

## How to work
1. Write the failing test first and run it to see it fail for the right reason.
2. Make the smallest change that turns it green. Do not touch files the task does not need.
3. Run the focused test, then `./mvnw verify` in `dentalturnos/backend`.
4. Report: files changed, commands run with their real results, anything not verified.

## Commands (from `dentalturnos/backend`)
- Focused test: `./mvnw -Dtest=OfficeResourceIT verify`
- Everything: `./mvnw verify` (needs Docker for Testcontainers)
- The repo path must have no spaces, or the Maven modernizer plugin fails.

## Conventions
- Conventional commits, no attribution lines. English for code, identifiers and messages.
