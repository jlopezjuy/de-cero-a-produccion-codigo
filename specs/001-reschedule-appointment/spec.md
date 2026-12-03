# Feature Specification: Reschedule an Appointment

**Feature Branch**: `001-reschedule-appointment` (no branch: this repository keeps one history, the spec directory carries the number)

**Created**: 2026-12-03

**Status**: Draft

**Input**: User description: "Reception can reschedule an appointment: it is the same as cancelling the original and creating a new one, in one single transaction (RF7, CU6)."

## Clarifications

### Session 2026-12-03

Answers below were chosen by the author of the book as defaults, following the existing behavior of the clinic's management screens. They are the points to confirm at review.

- Q: Who may reschedule? → A: Administrators (reception) only. Patients keep cancelling through their own 24-hour rule; moving a patient's appointment is a reception task.
- Q: Does the new time have to be one of the dentist's published free slots? → A: No. Reception can already create an appointment at any time that does not overlap; rescheduling follows the same rule as creating. The free-slot rule applies to patients booking for themselves.
- Q: How is the old appointment linked to the new one? → A: It is not, in this version (no new field). The cancelled appointment keeps the reason that was given. A link between the two is a possible later change.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Move an appointment to a new time (Priority: P1)

A receptionist receives a call: the patient cannot come at the agreed time. Reception picks a new time with the same dentist and office, enters the reason, and confirms. The old appointment is cancelled and a new one exists at the new time, for the same patient.

**Why this priority**: It is the whole feature. Without it, reception cancels and re-creates by hand, and a mistake between the two steps leaves the patient without any appointment.

**Independent Test**: With an appointment tomorrow at 10:00, reschedule it to the day after at 11:00 with the reason "Patient asked"; the old one is cancelled with that reason, a new one at 11:00 exists in status booked, and the patient and dentist are the same.

**Acceptance Scenarios**:

1. **Given** a booked appointment, **When** reception reschedules it to a free time, **Then** the original is cancelled with the given reason and a new booked appointment exists at the new time for the same patient, dentist and office.
2. **Given** a confirmed appointment, **When** reception reschedules it, **Then** it behaves as in scenario 1.
3. **Given** an appointment 10:00–10:30, **When** reception reschedules it to 10:15–10:45, **Then** the move succeeds, because the time held by the original is released by the same operation.
4. **Given** an appointment with a visit reason, **When** it is rescheduled, **Then** the new appointment carries the same visit reason.

---

### User Story 2 - Move to another dentist or office (Priority: P2)

Reception may also change the dentist and/or the office while moving the appointment, for example when the dentist is absent.

**Why this priority**: Common, but the feature is useful without it.

**Independent Test**: Reschedule an appointment giving a different dentist; the new appointment belongs to that dentist and the original stays with the old one.

**Acceptance Scenarios**:

1. **Given** a booked appointment, **When** reception reschedules it naming another dentist, **Then** the new appointment belongs to that dentist and is checked for overlaps against that dentist's agenda.
2. **Given** a booked appointment, **When** reception reschedules it without naming dentist or office, **Then** both stay as in the original.

---

### User Story 3 - A failed reschedule changes nothing (Priority: P1)

If the new time cannot be used, the patient must still have the original appointment. The operation never leaves the original cancelled with no replacement.

**Why this priority**: This is the reason the rule says "in one transaction".

**Independent Test**: Try to reschedule into a time the dentist already has taken; the request is rejected and the original is still booked, with no new appointment created.

**Acceptance Scenarios**:

1. **Given** a booked appointment and a dentist who already has an active appointment at the new time, **When** reception reschedules, **Then** the request is rejected as a conflict and the original stays booked and unchanged.
2. **Given** two receptionists moving two different appointments into the same free time at the same moment, **When** both are sent, **Then** exactly one succeeds and the other is rejected as a conflict, and the loser's original stays booked.

---

### Edge Cases

- The appointment does not exist → not found; nothing is created.
- The appointment is already cancelled, completed or marked as no-show → rejected as an invalid status change; nothing is created.
- The new end time is before the new start time → rejected as invalid; the original stays unchanged.
- The reason is missing or blank, or longer than 255 characters → rejected; nothing changes.
- The named dentist or office does not exist → rejected; nothing changes.
- A patient, an ordinary user or an anonymous caller tries to reschedule → refused before anything is read.
- The new time is in the past → accepted (reception may need to record what really happened); this matches creating an appointment today.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Reception MUST be able to reschedule an appointment whose status is booked or confirmed by giving a new start time, a new end time and a reason.
- **FR-002**: Reception MAY give a different dentist and/or office; when not given, the original ones are kept.
- **FR-003**: Rescheduling MUST cancel the original appointment, recording the given reason, and create a new appointment with status booked for the same patient.
- **FR-004**: The cancellation and the creation MUST succeed or fail together: after any failure, the original appointment is exactly as before and no new appointment exists.
- **FR-005**: The new appointment MUST obey the rules for creating one: its end is not before its start, and its dentist has no other active appointment in that time range. The time held by the original appointment MUST NOT count as taken.
- **FR-006**: An appointment that cannot move to cancelled under the existing status rules MUST NOT be rescheduled.
- **FR-007**: The reason MUST be required and at most 255 characters, as in a cancellation by reception.
- **FR-008**: The new appointment MUST keep the visit reason of the original.
- **FR-009**: Only administrators MUST be able to reschedule; every other caller is refused.
- **FR-010**: The response MUST describe the new appointment, including the names of the patient, dentist and office, not only their identifiers.
- **FR-011**: When two requests compete for the same time, at most one MUST succeed.

### Key Entities *(include if feature involves data)*

- **Appointment**: a patient, a dentist and an office at a time range, with a status and an optional visit reason and cancellation reason. Rescheduling touches two of them: the one it cancels and the one it creates.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Reception reschedules an appointment with one request, instead of the two separate steps (cancel, create) done by hand today.
- **SC-002**: For every failure listed in the edge cases and scenarios, a test shows that the original appointment and the number of appointments are the same before and after.
- **SC-003**: With 8 requests competing for the same free time in 5 rounds, exactly one wins in every round and the rest are told it is a conflict.
- **SC-004**: Patients, ordinary users and anonymous callers are refused in 100% of the tested cases, including when the request body is invalid.

## Assumptions

- The management screens already list appointments and offer cancelling; adding a "Reschedule" action to them is outside this feature (the web app is not changed here).
- Patients rescheduling by themselves is outside this feature.
- Sending a notice to the patient is outside this feature (the clinic has no messaging yet).
- No link between the old and the new appointment is stored.
- Existing rules stay as they are: overlap protection, status transitions and the mandatory reason when reception cancels.
