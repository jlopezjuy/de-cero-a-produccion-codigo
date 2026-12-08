# MiniStock — run the whole stack with Docker

Database + API + web (Nginx) + a one-shot bootstrap, built from the three Dockerfiles in this repository.

```bash
ministock/deploy/init-env.sh                                     # once: random secrets in ministock/deploy/.env (git-ignored)
docker compose -f ministock/deploy/compose.yaml up --build -d --wait api web db
docker compose -f ministock/deploy/compose.yaml up -d bootstrap  # checks the admin login; DEMO_DATA=true also loads the demo shop
ministock/deploy/smoke.sh                                        # 10 checks (16 with DEMO_DATA=true)
docker compose -f ministock/deploy/compose.yaml down -v          # stop and delete the data
```

Web: http://127.0.0.1:8091 · API: http://127.0.0.1:8090 (ports in `.env`; different from DentalTurnos' 8080/8081 so both stacks can run together).
Set `DEMO_DATA=true` in `.env`, or for one run: `DEMO_DATA=true docker compose … up -d bootstrap` and `DEMO_DATA=true ministock/deploy/smoke.sh`.

## What the smoke test proves

| Check | Why |
|-------|-----|
| Web serves the app and a deep link (`/mostrador`) | Nginx falls back to `index.html`. |
| `/api` answers through the web proxy | The browser needs no CORS and no API URL. |
| `admin/admin` and `user/user` are rejected, `admin` logs in with `ADMIN_PASSWORD` | The API closed the factory accounts before listening (`FactoryAccountsGuard`). |
| The database has no published port; API and web run as non-root | Hardening that a green health check would not notice. |
| Demo only: the seller reads the catalogue, cannot read reports; admin sees the low-stock product | Roles work in the production build. |
| Demo only: a sale takes **exactly** its quantity off the stock; asking for more is a 409 and changes nothing | The stock rules survive the real images, not just Testcontainers. |

## Limits

- **Not run on a real server.** The stack was verified locally with Docker (API image 631 MB, web 92 MB). HTTPS/Caddy, `ufw`, DNS and backups for MiniStock are not set up: `deploy/vps/` is DentalTurnos' and was not adapted.
- **Public `/api/register` is still open** (generated, and DentalTurnos left it too). A self-registered account only gets `ROLE_USER`, which the access rules refuse everywhere, but it is a door you may want closed.
- The demo seller is created through that registration plus an admin `PUT`, because the admin API cannot set a password.
- The mobile app is not part of the stack: point it at `API_BASE_URL`.
