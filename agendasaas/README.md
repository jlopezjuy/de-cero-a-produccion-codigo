# AgendaSaaS — multi-tenant booking (advanced challenge)

Many small businesses (barbershops, clinics, studios) share one platform. Each company has branches, employees, services, working hours, customers and bookings, and **must never see or change another company's data**.
This folder holds the **reference solution of the backend** (`backend/`) the **Angular panel** (`web/`) and the **Flutter customer app** (`mobile/`). The Docker stack is in `deploy/` (see `deploy/README.md`); HTTPS, backups and the deploy over SSH are in `deploy/vps/`, verified against a simulated server only.

## Run the tests

```bash
cd agendasaas/backend
./mvnw verify          # needs Docker (Testcontainers starts PostgreSQL)
```

The repo path must have no spaces, or the Maven modernizer plugin fails.

## Try it with demo data

```bash
cd agendasaas/backend
docker compose -f src/main/docker/postgresql.yml up -d --wait
./mvnw -Dspring-boot.run.arguments=--spring.liquibase.contexts=dev      # http://localhost:8080 (dev profile)
ADMIN_PASSWORD=admin DEMO_PASSWORD=choose-one python3 ../seed/seed_demo.py
cd ../web && npm ci && npm start                                          # http://localhost:4200
cd ../mobile && fvm flutter run --dart-define=API_BASE_URL=http://localhost:8080   # business code: barberia-norte, user cliente-norte
```

`seed/seed_demo.py` goes through the real API (so every rule applies) and creates two companies: Barbería Norte (owner `dueno-norte`, staff `staff-norte`) and Estética Sur (owner `dueno-sur`, green brand). Sign in with each and compare: they never see each other's data.
The `faker` Liquibase context is left out on purpose: its sample rows know nothing about companies.

## How the isolation works

One database, one schema, one `company_id` column on every business table (shared schema + discriminator).

| Requirement | Where it lives | Test |
|---|---|---|
| RF1 Every business row has a company and Hibernate filters by it | `@TenantId Long companyId` on the six entities | `TenantIsolationIT` (list / read / update / delete, for each entity) |
| RF2 The company comes only from the signed token (claim `tenant`), never from the body, URL or a header | `TenantResolver`, `AuthenticateController`, `TenantGuard.companyFor` | `aNewRowBelongsToTheCompanyOfTheTokenWhateverTheBodySays` (a forged `company` gets 403) |
| RF3 No valid tenant, nothing seen and nothing written (fail closed) | `TenantResolver.NO_TENANT`; a user with zero or two active memberships gets no claim | `aUserWithoutMembership…`, `aUserWithTwoActiveMemberships…`, `anInactiveMembership…` |
| RF4 Only the platform administrator manages companies and memberships | `SecurityConfiguration` | `onlyThePlatformAdministratorManagesCompaniesAndMemberships` |
| RF5 A booking cannot point at a customer, employee, service or branch of another company | `TenantGuard.requireOwn` (400) | `aBookingCannotReferenceARowOfAnotherCompany`, `anEmployeeCannotBeAttached…` |
| RF6 An employee cannot have two overlapping active bookings | `booking_no_overlap` (`EXCLUDE USING gist`, per company) + `BookingService` pre-check → 409 | `anEmployeeCannotHaveTwoOverlappingBookings`, `aCancelledBookingFreesTheEmployeesTime` |
| RNF1 Isolation proven end to end | real login, real JWT, real REST calls | `TenantIsolationIT` (31 cases) |
| RNF2 No native SQL on tenant entities | Hibernate does not filter native SQL; the code uses JPQL and Criteria only | review rule |
| Roles inside a company: `OWNER`, `MANAGER`, `STAFF` | claim `auth` gets `ROLE_<role>` from the user's single active membership | `staffReadsAndHandlesBookingsButOnlyOwnersAndManagersChangeTheSetup` |

| The brand of a company: colour and corner radius, readable | `BrandRules` (contrast of white text on it and of it on the page, both ≥ 4.5), `MyCompanyService`, `CompanyService` | `BrandRulesTest`, `MyCompanyIT` |

The isolation test was checked by sabotage: with the tenant resolver forced to "no filtering", 30 of its 31 cases fail.

## Who can call what

| Path | Read | Write |
|---|---|---|
| `/api/companies`, `/api/memberships` | platform admin | platform admin |
| `/api/my-company` (name, zone, brand of the company of the token) | any member | `OWNER` only, and only `PUT /api/my-company/brand` |
| `/api/branches`, `/api/employees`, `/api/service-offerings`, `/api/working-hours` | any member | `OWNER`, `MANAGER` |
| `/api/customers`, `/api/bookings` | any member | `OWNER`, `MANAGER`, `STAFF` |

Answers worth knowing: another company's id gives **404** on read, update and delete (the row does not exist for you); a body naming another company gives **403**; a reference to another company's row gives **400**; an overlapping booking gives **409**.

## Decisions and limits

- **Who edits the brand.** RF4 says the platform administrator manages companies; the owner needs to choose their own colour, so `PUT /api/my-company/brand` exists and changes only the brand of the company of the token (a body naming another company is ignored). The administrator can also set it through `/api/companies`, with the same validation.
- **Booking states are not restricted by the server yet.** The panel only offers sensible transitions (pending → confirmed → attended / no-show, cancel while not finished); a direct `PATCH` can still jump between states.
- **One active membership per user (MVP).** With zero or several, the token carries no tenant and the user sees nothing. A user who works for two companies needs a company switch; not built.
- **The company of a row is read-only in the API.** Send it or not: if it is there and is not yours, the request fails with 403. The response of a `POST` shows `company: null` because the relation is a read-only view of the `company_id` column.
- **Customers log in (CU4, CU5).** `MemberRole.CUSTOMER` is a membership like the others, so the tenant still comes only from the token. A customer signs up at `POST /api/public/companies/{slug}/signup` (the one call without a token: `TenantResolver.runAs` sets the company for that single transaction) and then uses `/api/me/**`: catalog, free slots, book, list and cancel their own bookings. Customers get 403 on every staff endpoint, including reads.
- **No email verification for customers (MVP).** The account is active at sign-up. Production would send a confirmation link first.
- **Any employee does any service.** Free slots are the employee's working hours minus active bookings, on a 15-minute step, in the company's time zone. There is no employee-to-service table yet.
- **Cancel rule.** A customer can cancel only their own booking while it is open (pending or confirmed) and in the future.
- **Tests run as "root".** `application.tenancy.unauthenticated-is-root: true` exists only in `src/test/resources/config/application.yml`, so the generated tests (which have no token) are not filtered. In production the same case is "no tenant".
- **Tenancy tests are not `@Transactional`.** Hibernate fixes the tenant when the session opens; a test transaction would hide the filter. They commit their data and clean it up (`TenantFixtures`).
- **Two generated tests were adapted:** `@WithMockUser` now carries `ROLE_ADMIN`/`ROLE_OWNER`, and the `PATCH` of a booking moves `startAt` and `endAt` together (a booking cannot end before it starts).
