# Research: Reschedule an Appointment

## R1. Cancel first, then create

- **Decision**: cancel and flush the original, then save the new appointment.
- **Why**: moving 10:00–10:30 to 10:15–10:45 for the same dentist overlaps the original. If the new one were saved first, the overlap check (and the database constraint) would reject it. Cancelled rows are excluded from both, so cancelling first frees the time (spec scenario 1.3).
- **Alternative rejected**: save first, cancel after. It forbids moving to a time that touches the old one.

## R2. One transaction through composition

- **Decision**: `AppointmentReschedulingService` is `@Transactional` and calls `AppointmentService.cancel` and `AppointmentService.save`. Both are `@Transactional` and join the caller's transaction, so a `RuntimeException` from the second step rolls back the first.
- **Why**: keeps `AppointmentService` unchanged (its constructor is used by other tests and the rules in it are already tested).
- **Alternative rejected**: a `reschedule` method inside `AppointmentService`. It would need the dentist and office repositories, changing the constructor for one feature.

## R3. The atomicity test cannot be `@Transactional`

- **Decision**: `AppointmentReschedulingIT` commits its own data and cleans it up, like `AppointmentConcurrencyIT`.
- **Why**: in a `@Transactional` test the service joins the *test's* transaction. After a failed reschedule the persistence context still holds the original as `CANCELLED`, so a check made inside the test sees a state that the database will never keep, and the test could pass or fail for the wrong reason. Only separate transactions show what a real request leaves behind.
- **Check**: the test reads the original through a new transaction after the failed request.

## R4. Unknown dentist or office

- **Decision**: reuse `UnknownBookingReferenceException` (already mapped to 400) after the original is found and before anything is changed.
- **Why**: same answer as when a patient books with an unknown dentist.

## R5. Response

- **Decision**: `201 Created` with the new appointment, reloaded with `findOne` so patient, dentist and office carry names.
- **Why**: the same lesson as chapter 7 (a saved entity built from a DTO keeps stub references); `MyAppointmentService.book` already reloads for that reason.

## R6. Status of the original

- **Decision**: only what `AppointmentStatusTransitions` allows to become `CANCELLED` (booked, confirmed) can be rescheduled. No new rule.
- **Why**: FR-006 asks for exactly this, and one table already says it.

## R7. Found while implementing: "same status" counts as allowed

- **Finding**: `AppointmentStatusTransitions.isAllowed(from, to)` returns true when `from == to`, so `AppointmentService.cancel` on an already cancelled appointment succeeds. Composing `cancel` + `save` therefore rescheduled a cancelled appointment and created a new one (the test for FR-006 failed with 201 instead of 400).
- **Decision**: the rescheduling service rejects a `CANCELLED` original explicitly. `AppointmentStatusTransitions` is not changed: "same status is not a transition" is what lets a PUT that keeps the status through, and other tests pin it.
- **Lesson for the method**: the plan said "reuse cancel, it applies the status rules". That was true for 4 of the 5 statuses. The test written from the spec found the fifth.
