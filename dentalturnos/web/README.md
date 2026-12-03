# DentalTurnos web (Angular 22 + Tailwind 4)

Reception panel: daily agenda, patients, weekly availability. Created with the official CLI (`ng new web --style=tailwind --routing`), separate from the JHipster backend.

## Run it

```bash
# 1. backend (from dentalturnos/backend, in a path without spaces): PostgreSQL + dev profile
docker compose -f src/main/docker/postgresql.yml up -d --wait
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev,api-docs

# 2. this app: /api is proxied to localhost:8080 (proxy.conf.json)
npm ci
npm start
```

Sign in with the development account that JHipster creates (`admin`, see the backend `README`). Those credentials exist only in the dev profile.

## Tests

```bash
npm test -- --watch=false   # Vitest: components, auth, clinic time zone. No backend needed
npm run build               # production build
```

## API client

`src/app/api/` is generated from the backend's OpenAPI document with `ng-openapi-gen`. Do not edit it by hand.

```bash
# with the backend running (profile api-docs) and a token for an administrator
curl -H "Authorization: Bearer $TOKEN" localhost:8080/v3/api-docs -o api-spec/dentalturnos-api-docs.json
npm run api:generate
```

## Decisions worth knowing

| Topic | Decision |
|---|---|
| Time zone | The server stores UTC instants. The agenda reads the day in `America/Argentina/Buenos_Aires` (`src/app/core/clinic-time.ts`), so an appointment at 23:30 is on that day even though it is already tomorrow in UTC. |
| Token | Kept in `sessionStorage` (gone when the tab closes). The interceptor adds it to API calls and signs out on a 401. |
| Authorization | The backend decides. The web app only hides screens it cannot use. |
| Patient search | Matches the start of the document number or any part of the last name, ignoring case but **not accents**: "alv" does not find "Álvarez". Accent-insensitive search needs PostgreSQL `unaccent`. |
| Availability | Slots can be added and removed. Editing a slot is remove + add. |
