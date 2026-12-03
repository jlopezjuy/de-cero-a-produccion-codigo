# Contract: `POST /api/appointments/{id}/reschedule`

Access: `ROLE_ADMIN` (existing matcher `/api/appointments/**`).

## Request

```json
{
  "startAt": "2027-06-02T14:00:00Z",
  "endAt": "2027-06-02T14:30:00Z",
  "dentistId": 12,
  "officeId": 3,
  "reason": "Patient asked to move it"
}
```

| Field | Rule |
|---|---|
| `startAt`, `endAt` | required, UTC instants; `endAt` not before `startAt` |
| `dentistId`, `officeId` | optional; default to the original's |
| `reason` | required, not blank, at most 255 characters |

## Responses

| Status | When | Body |
|---|---|---|
| 201 | Done | The new appointment (`status: BOOKED`, with `patient`, `dentist`, `office` names) |
| 400 | Invalid body, `endAt` before `startAt`, unknown dentist/office, original not in a status that can be cancelled | Problem detail (`error.invalidstatustransition`, validation errors, ...) |
| 401 | Not logged in | |
| 403 | Logged in but not an administrator (checked before the body) | |
| 404 | No appointment with that id | |
| 409 | The dentist has another active appointment in the new time (problem type `.../appointment-overlap`) | Problem detail |

In every non-201 case the original is unchanged and no appointment was created.
