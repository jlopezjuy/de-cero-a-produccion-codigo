# Chapter 8 practice: one task, two routes

**Task:** an office gets an optional street address, at most 120 characters. It must be stored, returned by the API, rejected when too long, and the change must apply to a database that already has data.

Both routes start from the same commit (`cap07-mobile`). The only difference is who changes the code and how.

## Route A — the generator (CLI)

```bash
# 1. edit jdl/dentalturnos.jdl: add `address String maxlength(120)` to Office
# 2. regenerate from the backend folder (the JDL must be inside the project)
cp ../../jdl/dentalturnos.jdl . && jhipster jdl dentalturnos.jdl --skip-install --skip-git --force
```

It took 3.5 s and printed "generated successfully". The diff ([`cli-force-route.diff`](cli-force-route.diff)) says otherwise:

| Check | Result |
|---|---|
| Files changed | 34 (+182 −379), for a one-field change |
| `./mvnw verify` | Does not compile: 26 errors in `.java` files |
| `SecurityConfiguration` | Role rules deleted: `/api/me/**` for `PATIENT` and the admin-only matchers are gone, the remaining `/api/**` rule only asks for a login, so by reading the code any logged-in user would reach the management API (not run: the project no longer compiles) |
| `AppointmentService` | −134 lines: overlap handling, slot validation and reference attachment gone |
| Repositories, `ExceptionTranslator`, `AuthoritiesConstants`, `pom.xml` | Hand-written queries, error mapping, the `PATIENT` role and `-Duser.timezone=UTC` removed |
| Office changeset | The **original** changeset was edited in place |

Against a database that already ran the original changeset, the app refuses to start:

```text
Validation Failed:
     1 changesets check sum
```

Route A as run is not a way to add a field to an app that has hand-written code. `--force` answers "yes" to every overwrite; the generator does not know which lines are yours. (Running without `--force` asks file by file; this practice did not try that route.)

## Route B — the agent, with minimal context

The agent got [`AGENTS.md`](../../AGENTS.md) (27 lines: layout, hard rules, how to work, commands) and the task in one sentence. Steps it followed:

1. **Test first.** `OfficeAddressIT` (4 tests: stored and returned, optional, 121 characters rejected, 120 accepted). Run: 2 failures, for the right reason (`No value at JSON path "$.address"` and `expected:<400> but was:<201>`).
2. **Smallest change.** Field in `Office` and `OfficeDTO` (the MapStruct mapper needs no change), a **new** changeset `20261205100000_office_address.xml` included in `master.xml`, `.jhipster/Office.json` and the JDL kept in sync.
3. **Verify.** `OfficeAddressIT` 4/4, `OfficeResourceIT` 16/16, the three Office unit tests green; then the whole `./mvnw verify`.
4. **Upgrade path.** Same database, first at the previous version (17 changesets), then with this change: 18 changesets, `office` now has `id, name, address`, app starts.

| Check | Result |
|---|---|
| Files changed | 7 of the project (+118 −1), plus `AGENTS.md` |
| Existing code touched | `master.xml` (one include) and the two classes of the entity |
| Existing database | Upgrades with a new changeset |

## Review the diff before accepting it

The checklist that separates Route A from Route B in ten seconds:

- [ ] Does the diff name only files the task needs? (`git diff --stat`)
- [ ] Any deleted lines in code you wrote by hand? (`git diff | grep '^-' | grep -v '^---'`)
- [ ] Was an existing Liquibase changeset edited? Existing changesets must be untouched.
- [ ] Is there a test that failed before and passes now?
- [ ] Did the full suite run, and do you have its real output?
- [ ] Is anything left unverified (generated clients, mobile, docs), and does the report say so?

## What was not done

- The generated Angular client (`dentalturnos/web/src/app/api`) was not regenerated: the web app does not use `address`. Regenerating it is a task for the next change that needs the field.
- The agent route took several minutes, the generator 3.5 s. The generator is fast at the wrong thing here.
