# Data Model: Reschedule an Appointment

No schema change. No Liquibase changeset, no JDL change, no new column.

The feature writes two rows of the existing `appointment` table:

| Row | Change |
|---|---|
| Original | `status` → `CANCELLED`, `cancel_reason` → the given reason |
| New | `status` = `BOOKED`; `patient` and `reason` copied from the original; `dentist`/`office` from the request or the original; `start_at`/`end_at` from the request |

The original and the new appointment are not linked (spec, Clarifications). If a link is wanted later it is a new nullable column added by a new changeset, and a spec of its own.
