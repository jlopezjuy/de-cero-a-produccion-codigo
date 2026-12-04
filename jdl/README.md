# Data models

| File | Project | Chapter |
|---|---|---|
| `dentalturnos.jdl` | DentalTurnos | 3 |
| `ministock.jdl` | MiniStock | 13 (challenge) |

Generate a backend (the JDL file must be inside the project folder):

```bash
mkdir dentalturnos && cp jdl/dentalturnos.jdl dentalturnos/ && cd dentalturnos
jhipster jdl dentalturnos.jdl
```

## What the JDL expresses, and what it cannot

JDL describes structure: entities, field types, simple validations, uniqueness, relationships, pagination, DTOs and the service layer. Rules that compare fields, look at other rows, depend on who is calling or on the current time are code, and every one of them gets a test.

| Requirement | In the JDL | Where it is implemented |
|---|---|---|
| RF1 Unique document number and licence number | `unique` | Database constraint (Liquibase) |
| Email format, maximum lengths | `pattern`, `maxlength` | Bean Validation on the entity and DTO |
| `endAt` after `startAt` | Not expressible (compares two fields) | Service validation, chapter 4 |
| `endTime` after `startTime` (availability slot) | Not expressible (compares two fields) | Service validation, chapter 6 (it was missing in chapter 4; found while building the availability screen) |
| RF4 A dentist has no overlapping active appointments | Not expressible (looks at other rows) | Service check + PostgreSQL exclusion constraint, chapter 4 (`AppointmentOverlapIT`, `AppointmentConcurrencyIT`) |
| RF5 Patients cancel at least 24 h ahead | Not expressible (depends on the current time and on who is calling) | Service, chapter 5 (needs roles) |
| RF6 Valid status transitions | Only the enum values | `AppointmentStatusTransitions`, chapter 4 |
| Patients only see their own appointments | Not expressible (depends on the caller) | `/api/me/appointments`, chapter 5 |
| RF7 Reschedule = cancel + create in one transaction | Not expressible | `AppointmentReschedulingService`, chapter 9 (`specs/001-reschedule-appointment`; `AppointmentReschedulingIT`, `AppointmentReschedulingConcurrencyIT`) |
| Fields that are never `TextBlob` | — | On PostgreSQL `TextBlob` stores a large-object id in a `text` column; use `String` with `maxlength` |
