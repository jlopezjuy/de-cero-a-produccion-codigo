# Quickstart: see it working

Run from `dentalturnos/backend`, with Docker running.

1. Automated proof: `./mvnw -Dtest='AppointmentReschedulingIT,AppointmentReschedulingConcurrencyIT,AccessRulesIT' verify`
2. Real API (dev profile, `./mvnw`): log in as an administrator, take a booked appointment id and call

```bash
curl -s -X POST http://localhost:8080/api/appointments/$ID/reschedule \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"startAt":"2027-06-02T14:00:00Z","endAt":"2027-06-02T14:30:00Z","reason":"Patient asked"}'
```

3. Expect `201` with `status: BOOKED`, then `GET /api/appointments/$ID` shows `CANCELLED` with the reason.
4. Repeat the same call for a time the dentist already has: expect `409`, and `GET /api/appointments/$ID` still `BOOKED`.
