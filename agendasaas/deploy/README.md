# AgendaSaaS — run the whole stack with Docker

Database + API + web (Nginx) + a one-shot bootstrap, built from the two Dockerfiles in this repository.

```bash
agendasaas/deploy/init-env.sh                                     # once: random secrets in agendasaas/deploy/.env (git-ignored)
docker compose -f agendasaas/deploy/compose.yaml up --build -d --wait api web db
docker compose -f agendasaas/deploy/compose.yaml up -d bootstrap  # checks the admin login; DEMO_DATA=true also loads the two demo companies
agendasaas/deploy/smoke.sh                                        # 10 checks (18 with DEMO_DATA=true)
docker compose -f agendasaas/deploy/compose.yaml down -v          # stop and delete the data
```

Web: http://127.0.0.1:8101 · API: http://127.0.0.1:8100 (ports in `.env`; different from DentalTurnos (8080/8081) and MiniStock (8090/8091), so the three stacks can run together).
Set `DEMO_DATA=true` in `.env`, or for one run: `DEMO_DATA=true docker compose … up -d bootstrap` and `DEMO_DATA=true agendasaas/deploy/smoke.sh`.
The demo accounts (`dueno-norte`, `staff-norte`, `dueno-sur`, `cliente-norte`) all use `DEMO_PASSWORD` from `.env`.

## What the smoke test proves

| Check | Why |
|-------|-----|
| Web serves the app and a deep link (`/agenda`) | Nginx falls back to `index.html`. |
| `/api` answers through the web proxy | The browser needs no CORS and no API URL. |
| `admin/admin` and `user/user` are rejected, `admin` logs in with `ADMIN_PASSWORD` | The API closed the factory accounts before listening (`FactoryAccountsGuard`). |
| The database has no published port; API and web run as non-root | Hardening that a green health check would not notice. |
| Demo only: the public page of a company works without login, an unknown code is 404 | The mobile app's first call. |
| Demo only: Barbería Norte sees its branches, Estética Sur does not | Tenant isolation survives the production images, not just Testcontainers. |
| Demo only: a customer cannot read `/api/customers` (403) | The customer role is closed on staff endpoints. |
| Demo only: a customer books a free slot, the same slot is refused (409), the cancel works | CU4 and CU5 end to end through the real images. |

The smoke test was checked by sabotage: with the web container stopped, 14 of its checks fail.

## Server with HTTPS and backups

`vps/` adds Caddy (HTTPS), provisioning, deploy over SSH, a daily database backup and a restore: see `vps/README.md`.

## Mobile

The Flutter app is not part of the stack: build it with `--dart-define=API_BASE_URL=http://<host>:8100` (the API port; there is no CORS on mobile).

## Limits

- **Not run on a real server.** The stack was verified locally with Docker (API image 631 MB, web 92 MB). HTTPS with Caddy, the daily backup and the restore are in `vps/` and were verified against a simulated server only (see `vps/README.md`): `ufw`, DNS and a real certificate were not.
- **Public `/api/register` is still open** (generated). A self-registered account has no membership, so its token carries no tenant and it sees nothing, but it is a door you may want closed.
- The demo accounts are created through that registration plus an admin `PUT`, because the admin API cannot set a password.
