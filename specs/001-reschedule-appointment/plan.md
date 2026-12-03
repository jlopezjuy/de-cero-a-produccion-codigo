# Implementation Plan: Reschedule an Appointment

**Branch**: `001-reschedule-appointment` | **Date**: 2026-12-03 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/001-reschedule-appointment/spec.md`

## Summary

One new endpoint, `POST /api/appointments/{id}/reschedule`, for administrators. A new `AppointmentReschedulingService` runs in one transaction and composes what already exists: `AppointmentService.cancel` (status rules, mandatory reason) followed by `AppointmentService.save` (end-after-start, overlap check, database exclusion constraint, managed references). Because both steps join the same transaction, any failure rolls the cancellation back. No schema change, no new dependency. See [research.md](research.md) for why the original is cancelled *first*.

## Technical Context

**Language/Version**: Java 21, Spring Boot 4.1.1 (JHipster 9.4.0 output)

**Primary Dependencies**: Spring MVC, Spring Data JPA/Hibernate 7, MapStruct (already present); nothing new

**Storage**: PostgreSQL 18, existing exclusion constraint `appointment_no_overlap` (rows with status `CANCELLED` are excluded)

**Testing**: JUnit 5, MockMvc integration tests on Testcontainers PostgreSQL (`./mvnw verify`)

**Target Platform**: the existing backend (`dentalturnos/backend`)

**Project Type**: web-service (REST API); clients are separate projects and are not changed

**Performance Goals**: none beyond the current request path (one read, two writes)

**Constraints**: all-or-nothing; at most one winner when requests compete for the same time

**Scale/Scope**: one endpoint, one service, one request record, ~4 test classes

## Constitution Check

| Principle | How this plan complies |
|---|---|
| I. Test first, seen failing | `tasks.md` puts each test before its code and requires the failing run to be recorded |
| II. Rules in service, enforced twice | The rule lives in `AppointmentReschedulingService`; overlap is still enforced by the existing service check and the database constraint |
| III. No regeneration, new changesets only | No generator run; no schema change, so no changeset |
| IV. Security by default, UTC | Covered by the existing `/api/appointments/**` admin matcher; a test proves it, with an invalid body. Instants in UTC |
| V. Report only what was observed | `quickstart.md` lists the checks to run against the real API; the final report says what was run |

No violations: the Complexity Tracking table is empty.

## Project Structure

### Documentation (this feature)

```text
specs/001-reschedule-appointment/
├── spec.md
├── plan.md              # this file
├── research.md          # decisions and the reasons for them
├── data-model.md        # no schema change, and why
├── contracts/
│   └── reschedule-appointment.md
├── quickstart.md        # how to see it working
├── tasks.md
└── checklists/requirements.md
```

### Source Code

```text
dentalturnos/backend/src/main/java/com/example/dentalturnos/
├── service/dto/RescheduleAppointmentRequest.java        # new: record
├── service/AppointmentReschedulingService.java          # new
└── web/rest/AppointmentReschedulingResource.java        # new

dentalturnos/backend/src/test/java/com/example/dentalturnos/web/rest/
├── AppointmentReschedulingIT.java                       # new: non-transactional, see research.md
├── AppointmentReschedulingConcurrencyIT.java            # new
└── AccessRulesIT.java                                   # extended: reschedule is admin-only
```

**Structure Decision**: same layout as the cancellation feature (`AppointmentCancellationResource` + request record), so the new files sit next to the ones a reader already knows. `AppointmentService` is not edited.

## Reuse and invariants

The new service MUST call these instead of re-implementing them:

- `AppointmentService.cancel(id, reason)`: applies `AppointmentStatusTransitions` and stores the reason.
- `AppointmentService.save(dto)`: validates the time range and the overlap, attaches managed references (so the response carries names), and reports a database overlap rejection as `AppointmentOverlapException`.
- `AppointmentService.findOne(id)`: reloads the saved appointment with its relations for the response, as `MyAppointmentService.book` does.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| None | | |
