# De cero a producción — code

Companion code for the book *De cero a producción*. Each chapter ends at a Git tag, so you can check out the exact state the chapter describes.

## Quick path

1. Install the tools listed in chapter 1.
2. Check them:

   ```bash
   scripts/check-env.sh
   ```

3. Check out the tag of the chapter you are reading, for example `git checkout cap01-entorno`.

## Tested versions

| Tool | Version |
|---|---|
| Java (JDK) | 21 LTS (25 also accepted) |
| Node.js | 24 LTS (22.18+ accepted with a warning) |
| JHipster | 9.4.0 exactly |
| Docker / Compose | 29 / v2 or later |
| Git | 2.40 or later |
| FVM | 4 or later (Flutter is pinned per project in `.fvmrc`) |

## Tags

| Tag | Chapter |
|---|---|
| `cap01-entorno` | 1. Preparar el entorno |
| `cap02-cli` | 2. Trabajar inteligentemente con CLI |
| `cap03-modelo` | 3. De la idea al modelo de datos |
| `cap04-backend` | 4. JHipster y Spring Boot (solo backend): sin turnos superpuestos y transiciones de estado |
| `cap05-seguridad` | 5. Seguridad: roles, `/api/me/appointments`, cancelación con regla de 24 h |
| `cap06-web` | 6. Angular: agenda diaria, pacientes y disponibilidad contra la API real |
| `cap07-mobile` | 7. Flutter: login, mis turnos, reservar y cancelar contra la API real; el backend valida que la reserva sea un horario ofrecido |
| `cap08-ia` | 8. IA: la misma tarea con el generador (`--force` rompe el proyecto) y con un agente con `AGENTS.md` y test primero (`practice/cap08/`); los consultorios ganan una `address` opcional |
| `cap09-sdd` | 9. SDD con Spec Kit 1.4.7: constitución, spec, plan y tareas de `specs/001-reschedule-appointment`, y la implementación que los sigue (`POST /api/appointments/{id}/reschedule`) |
| `cap10-docker` | 10. Docker: `deploy/` levanta base, API y web con un comando, con datos de demostración y un `smoke.sh` que lo comprueba desde afuera |
| `cap11-ci` | 11. CI: `.github/workflows/ci.yml` con cinco jobs (backend, web, mobile, stack, repository) y `scripts/ci-local.sh`, que corre los mismos comandos en tu máquina. **Verde en GitHub Actions con los cinco jobs** (ver el historial de `main`) |
| `cap12-vps` | 12. Despliegue con HTTPS: `deploy/vps/` (aprovisionar, desplegar con Caddy, smoke test por HTTPS) y un servidor simulado en Docker para probarlo sin contratar nada. **Verificado solo en la simulación, no en un VPS real**: faltan DNS, Let's Encrypt y firewall (ver `deploy/vps/README.md`) |
| `ministock-v1` | 13a. MiniStock, solución de referencia del **backend**: `ministock/` (checkout transaccional con bloqueo optimista, anulación, recepción de compras, ajustes, reportes y roles `SELLER`/`ADMIN`). **Falta** el escaneo con cámara y el servidor real; el stack Docker está en `ministock/deploy/`; ver `ministock/README.md` |
| `agendasaas-v1` | 13b. AgendaSaaS, **backend multi-tenant**: `agendasaas/` (una base, `company_id` filtrado por Hibernate `@TenantId`, tenant solo desde el JWT, roles `OWNER`/`MANAGER`/`STAFF`, sin solapamientos por empleado). más el **panel Angular** `agendasaas/web/` con la marca de cada empresa (color y esquinas con contraste AA validado al guardar). más la **app Flutter del cliente** `agendasaas/mobile/` (código del negocio, reservar servicio → profesional → horario, cancelar; el color de cada empresa como tema; registro público de clientes con rol `CUSTOMER`). más el **stack Docker** `agendasaas/deploy/` (base, API, web y un `smoke.sh` de 18 comprobaciones, entre ellas el aislamiento entre empresas y reservar/cancelar como cliente). más el **despliegue con HTTPS** `agendasaas/deploy/vps/` (Caddy, aprovisionar, desplegar por SSH, backup diario y restauración comprobada contra un servidor simulado en Docker). **Falta** probarlo en un servidor real; ver `agendasaas/README.md` |

## Tests

```bash
scripts/test/check-env.test.sh   # seconds, no Docker needed
scripts/test/repo-modes.test.sh   # seconds: scripts are stored as executable
scripts/test/cap02.test.sh       # about a minute, needs Docker and port 8080 free
scripts/test/cap03.test.sh       # a few minutes, needs Docker (Testcontainers)
(cd dentalturnos/backend && ./mvnw verify)   # chapters 4-6 rules: about 3 minutes, needs Docker
(cd dentalturnos/web && npm ci && npm test -- --watch=false && npm run build)   # chapter 6: about a minute, no backend needed
(cd dentalturnos/mobile && fvm flutter analyze && fvm flutter test)   # chapter 7: about a minute, no backend needed
scripts/ci-local.sh              # chapter 11: the five CI jobs on your machine (needs Java 21, Node 24, FVM, Docker; path without spaces)
```

## Roles (chapter 5)

| Role | Can use |
|---|---|
| `ROLE_ADMIN` | the management API: patients, dentists, specialties, offices, availability slots, appointments, `POST /api/appointments/{id}/cancel` (any time, reason required) and `POST /api/appointments/{id}/reschedule` (cancels the original and creates the new one in a single transaction; `specs/001-reschedule-appointment`) |
| `ROLE_PATIENT` | only `/api/me/**`: list, read, book and cancel their own appointments (cancel needs 24 h notice) |
| `ROLE_USER` | nothing useful: self-registered accounts cannot reach clinic data |

A patient books only a time the dentist offers (chapter 7): `GET /api/me/specialties`, `GET /api/me/dentists?specialtyId=` and `GET /api/me/dentists/{id}/free-slots?date=yyyy-MM-dd` list the choices, and a booking that is not one of those times is a 400 `error.slotnotavailable` (409 if it was just taken).

Not yet: the dentist role (it needs a Dentist-to-User link in the JDL).

## Known issue: paths with spaces

`./mvnw verify` fails with a bare `IllegalArgumentException` in `modernizer-maven-plugin` when the project path contains a space (verified with 3.5.0, the version JHipster 9.4.0 configures). `scripts/check-env.sh` reports it. Clone the repository to a path without spaces.

## Adding a script

This repository was created on a filesystem that does not keep Unix modes, so Git has `core.fileMode=false`. After adding a script run `git update-index --chmod=+x <file>`; `scripts/test/repo-modes.test.sh` fails otherwise.

Secrets are never committed: only `.env.example` files are versioned.
