# AgendaSaaS mobile

Customer app: the customer types the business code, signs in (or signs up) and books or cancels an appointment. The colour and corner radius of each company become the app theme.

Flutter 3.50.0 pinned with FVM (`.fvmrc`). Provider + MVVM, `Result`/`Command` for async work, `timezone` for the company's own time zone.

## Run

```bash
cd agendasaas/mobile
fvm flutter pub get
fvm flutter run --dart-define=API_BASE_URL=http://localhost:8080
```

The backend must be running (see `../README.md`). Demo business code: `barberia-norte`. On Android emulators use `http://10.0.2.2:8080`.

## Test

```bash
fvm flutter analyze && fvm flutter test
```

## Layout

`lib/data` (services, repositories) · `lib/domain/models` · `lib/ui/<feature>` (viewmodel + screen) · `lib/utils`.
