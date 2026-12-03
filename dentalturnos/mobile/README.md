# DentalTurnos mobile (Flutter 3.50 via FVM)

Patient app: sign in, see your appointments, book one (specialty, dentist, day, time, confirm) and cancel it. Created with the official CLI (`flutter create`), pinned with FVM, separate from the JHipster backend. It talks to the real API under `/api/me/**`.

## Run it

```bash
# 1. backend (from dentalturnos/backend, in a path without spaces): PostgreSQL + dev profile
docker compose -f src/main/docker/postgresql.yml up -d --wait
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev,api-docs

# 2. this app (the .fvmrc pins Flutter 3.50.0)
fvm install
fvm flutter pub get
fvm flutter run                                              # iOS simulator: reaches your Mac at localhost
fvm flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080   # Android emulator
```

You need a patient account: a user with `ROLE_PATIENT` linked to a patient (see the backend `README`, chapter 5). The `admin` account is not a patient: its calls to `/api/me/**` answer 403 and the app shows a generic error.

Debug builds allow plain HTTP to the dev backend (`NSAllowsLocalNetworking` on iOS, `usesCleartextTraffic` in the debug manifest on Android). A release build must use HTTPS.

## Tests

```bash
fvm flutter analyze
fvm flutter test            # view models, repositories, API client, widgets. No backend needed
```

## Architecture (official Flutter guide)

```
lib/
  data/services/       ApiClient (HTTP, bearer token, error mapping), TokenStore (Keychain / encrypted prefs)
  data/repositories/   Auth, Appointment, Catalog: map API JSON to domain models, return Result
  domain/models/       Appointment, Specialty, Dentist, FreeSlot
  ui/<feature>/        ViewModel (ChangeNotifier + Command) and the screens that listen to it
  utils/               Result, Command, clinic time helpers
```

Times: the API sends UTC instants; the clinic works in America/Argentina/Buenos_Aires (UTC-3). `lib/utils/clinic_time.dart` converts at the edge, so no screen touches time zones.

Rules the app applies, and the API enforces again: a patient cancels with at least 24 h of notice (the button is hidden inside that window; a 400 `error.cancellationtoolate` is handled if the clocks disagree); a booking must be one of the times the dentist offers (a 409 or 400 `error.slotnotavailable` sends the patient back to the times, refreshed).
