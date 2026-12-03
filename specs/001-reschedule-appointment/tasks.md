# Tasks: Reschedule an Appointment

**Input**: `specs/001-reschedule-appointment/` (spec, plan, research, data-model, contracts)

**Prerequisites**: plan.md, spec.md. Tests come first in every phase: write them, run them, **record the failing output**, then implement (constitution I).

**Format**: `[ID] [P?] [Story] Description`. All paths are under `dentalturnos/backend/src/` unless stated. Commands run from `dentalturnos/backend`.

## Phase 1: Setup

- [x] T001 Confirm the baseline is green. Satisfied by the clean-clone `./mvnw verify` of `cap08-ia` (114 unit + 332 IT) on the same code; not re-run separately

## Phase 2: User Story 1 - Move an appointment to a new time (P1) 🎯 MVP

**Independent test**: reschedule a booked appointment; old one cancelled with the reason, new one booked.

- [x] T002 [US1] Write `test/.../web/rest/AppointmentReschedulingIT.java` (not `@Transactional`, with cleanup; see research R3): scenarios 1.1 (booked), 1.2 (confirmed), 1.3 (move by 15 minutes onto the original's own time), 1.4 (visit reason copied), response carries names (FR-010). Send raw JSON so the test compiles before the code exists.
- [x] T003 [US1] Run it and **save the failing output** (expected: 404/405 because the route does not exist) to `evidence/red-us1.txt`
- [x] T004 [P] [US1] Create `main/.../service/dto/RescheduleAppointmentRequest.java` (record: `@NotNull startAt`, `@NotNull endAt`, `dentistId`, `officeId`, `@NotBlank @Size(max=255) reason`), next to `AdminCancelAppointmentRequest`
- [x] T005 [US1] Create `main/.../service/AppointmentReschedulingService.java` following plan "Reuse and invariants" and research R1, R2, R4
- [x] T006 [US1] Create `main/.../web/rest/AppointmentReschedulingResource.java` (`POST /api/appointments/{id}/reschedule`, 201, 404 when the id is unknown)
- [x] T007 [US1] Run T002's tests until green

**Checkpoint**: User Story 1 works on its own.

## Phase 3: User Story 3 - A failed reschedule changes nothing (P1)

**Independent test**: every failure leaves the original `BOOKED` and the appointment count unchanged.

- [x] T008 [US3] Add to `AppointmentReschedulingIT`: new time taken by another appointment → 409; original already `CANCELLED` or `COMPLETED` → 400 `invalidstatustransition`; `endAt` before `startAt` → 400; missing, blank and 256-character reason → 400; unknown dentist → 400; unknown appointment id → 404. After each, read the original **in a new transaction** and count the appointments
- [x] T009 [US3] Run and save the output to `evidence/us3-first-run.txt`. Result: 1 real failure (FR-006, a cancelled original was rescheduled: research R7, `evidence/red-fr006-cancelled-original.txt`; the other 5 first failures were a wrong expectation in my test setup, fixed in the test). Service fixed
- [x] T010 [US3] **Mutation check**: remove `@Transactional` from the new service, run the overlap-failure test, save the failing output (`evidence/mutation-no-transaction.txt`: the original is left cancelled), then restore it. This shows the atomicity test is able to fail
- [x] T011 [US3] Write `AppointmentReschedulingConcurrencyIT` (8 originals at different times, 8 threads moving them to the same free time, 5 rounds): exactly one 201 per round, the other seven 409, the seven originals still booked

**Checkpoint**: failure and concurrency paths proven.

## Phase 4: User Story 2 - Another dentist or office (P2)

- [x] T012 [US2] Add tests: different dentist (checked against that dentist's agenda, so a time free for the old dentist but taken for the new one → 409), different office, neither given → both kept
- [x] T013 [US2] Run; implement whatever fails. Result: green at once (the service already defaulted dentist and office)

## Phase 5: Access and polish

- [x] T014 Extend `AccessRulesIT`: a patient, a plain user and an anonymous caller are refused on `POST /api/appointments/{id}/reschedule`, with a `{}` body (403 / 401, never 400)
- [x] T015 [P] Docs: the endpoint in the root `README.md` and the RF7 row of `jdl/README.md`
- [x] T016 Consistency check (the `/speckit-analyze` job, done by hand): every FR and SC maps to at least one test (`evidence/coverage.md`); it found one missing test (unknown office), added
- [x] T017 Full build `./mvnw verify` (114 unit + 347 IT, then +1 IT added) and the real API steps of `quickstart.md` (`evidence/real-api.txt`; the patient step was not run there)

## Dependencies

- T001 → T002 → T003 → T004–T006 → T007
- US3 and US2 need US1's code; US2 and US3 do not depend on each other
- T017 last
