# Coverage: every requirement has a test

Checked by hand against the test names (the `/speckit-analyze` job). `R` = `AppointmentReschedulingIT`, `C` = `AppointmentReschedulingConcurrencyIT`, `A` = `AccessRulesIT`.

| Requirement | Test |
|---|---|
| FR-001 booked or confirmed can be rescheduled | R `aBookedAppointmentMovesToTheNewTime`, `aConfirmedAppointmentCanBeMovedToo` |
| FR-002 optional dentist and office, defaults kept | R `theAppointmentCanMoveToAnotherDentistWhoseAgendaIsChecked`, `theAppointmentCanMoveToAnotherOfficeKeepingTheDentist`; defaults in `aBookedAppointmentMovesToTheNewTime` |
| FR-003 original cancelled with reason, new one booked, same patient | R `aBookedAppointmentMovesToTheNewTime` |
| FR-004 all or nothing | R `assertUntouched` in every failure test; mutation `mutation-no-transaction.txt` shows 3 of them fail without the transaction |
| FR-005 same rules as creating; own time counts as free | R `aTimeTakenByAnotherAppointmentIsAConflict...`, `anEndBeforeTheStartIsRejected...`, `anAppointmentCanMoveOntoTimeItHeldItself` |
| FR-006 only statuses that can be cancelled | R `anAlreadyCancelledOrCompletedAppointmentCannotBeRescheduled` (this one found the "same status" gap, research R7) |
| FR-007 reason required, max 255 | R `aMissingBlankOrTooLongReasonIsRejectedAndNothingChanges` |
| FR-008 visit reason kept | R `theVisitReasonAndTheNamesTravelToTheNewAppointment` |
| FR-009 administrators only | A `reschedulingIsForAdministratorsEvenWithAnInvalidBody` |
| FR-010 response carries names | R `theVisitReasonAndTheNamesTravelToTheNewAppointment` |
| FR-011 one winner under competition | C `whenManyAppointmentsMoveIntoTheSameTimeExactlyOneWins` (mutation `mutation-concurrency-no-transaction.txt`) |
| SC-001 one request | the endpoint itself |
| SC-002 failures leave the same state | R (see FR-004) |
| SC-003 8 requests × 5 rounds, one winner | C |
| SC-004 refused in 100% of cases, even with an invalid body | A (patient, plain user, anonymous; body `{}`) |
| Edge: unknown appointment → 404 | R `anUnknownAppointmentIsNotFoundAndNothingIsCreated` |
| Edge: unknown dentist → 400 | R `anUnknownDentistIsRejectedAndTheOriginalStaysBooked` |
| Edge: unknown office → 400 | R `anUnknownOfficeIsRejectedAndTheOriginalStaysBooked` (added after the first coverage pass found it missing) |
| Edge: new time in the past accepted | **No test.** Behavior is "no check", nothing to assert but the absence of one |
