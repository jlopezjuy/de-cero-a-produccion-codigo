# AgendaSaaS web — the panel

Angular 22 (zoneless, signals, OnPush), Tailwind 4 and Vitest. For the staff of a company: the day's agenda per branch, the setup (branches, professionals, services) and the brand of the company.

## Run it

```bash
cd agendasaas/web
npm ci
npm test -- --watch=false
npm start               # http://localhost:4200, /api is proxied to the backend on :8080 (proxy.conf.json)
```

The backend needs the `dev` profile and the demo data: see `agendasaas/README.md` ("Try it with demo data").

## What each role sees

| Screen | Owner | Manager | Staff |
|---|---|---|---|
| Agenda: bookings of a day and branch, change state, new booking, new customer | yes | yes | yes |
| Configuración: lists | yes | yes | yes |
| Configuración: add branches, professionals, services | yes | yes | read only |
| Configuración: brand of the company | yes | no | no |

The panel hides what the server would refuse (it reads the roles from the token), but the server decides: hiding a button is not a permission.

## The brand per company

The company's colour and corner radius arrive from `GET /api/my-company` and become two CSS variables on `<html>` (`--brand`, `--radius`, `ThemeService`). Everything coloured reads them, so changing a company's brand needs no rebuild.
The owner picks a colour with a live preview. Before saving, `core/brand.ts` measures the contrast of white text on it and of it on the page; under 4,5 in either, it is refused with the numbers. The server repeats the same check (`BrandRules`), so a hand-made request cannot skip it.

## The hours are the company's, not the browser's

A booking is an instant; "10:30 on the 4th" only means something with a zone. `core/schedule.ts` turns a date and a time of the company into an instant and back, with daylight saving (tested for Buenos Aires and Madrid). The day view asks the server for `[start of the day, start of the next)` in the company's zone.

## Files

- `src/app/core/brand.ts`, `schedule.ts`, `token.ts`, `booking-status.ts` — pure functions, tested alone.
- `src/app/core/theme.service.ts` — the company and its brand; `auth.service.ts` — the token and the session read from it.
- `src/app/agenda/`, `setup/`, `shell/`, `login/` — the pages.
- `src/app/api/` — generated from `api-spec/agendasaas-api-docs.json` with `npm run api:generate`. After changing the backend API: download `/v3/api-docs` (admin token) over that file and generate again.
