# AgendaSaaS — deploy to a server with HTTPS

Same stack as `agendasaas/deploy/compose.yaml`, plus Caddy in front: it gets the certificate, redirects http to https and is the only thing that listens on the server. No registry needed: images travel over SSH. A daily database backup is scheduled by the deploy.

## What was verified, and what was not

Everything ran end to end against a **simulated server** (an Ubuntu 24.04 container with its own Docker daemon, installed by `provision.sh`). It was **not** run on a real VPS.

| Verified in the simulation | NOT verified (needs a real server) |
|---|---|
| `provision.sh`: Docker and cron install, `deploy` user, SSH key copy, SSH hardening | Firewall (`ufw`): skipped in the simulation, the container has none |
| `deploy.sh`: build, copy over SSH, secrets created once, stack up, backup schedule written | A real DNS record pointing to the server |
| Caddy serves HTTPS, http redirects to https, HSTS header | The Let's Encrypt certificate: the simulation uses Caddy's local CA, so issuance, rate limits and renewal are untested |
| Only Caddy publishes ports; secrets file is mode 600 | Network, disk and memory limits of a small VPS |
| `backup.sh` + `restore.sh`: back up, delete the bookings, restore, same count, API answers | That cron really fires at 03:00 (the container runs no cron daemon: only the entry is checked) |
| Update (second deploy) keeps secrets and data; stack returns after a reboot | Copying backups off the server (nothing does it yet) |

## Try it without a server

Needs Docker and about 4 GB of free disk. The first run downloads packages and images. It uses ports 80, 443 and 2223 of your machine, so do not run it together with the DentalTurnos simulation.

```bash
agendasaas/deploy/vps/sim/up.sh            # a fresh "server", provisioned with the real provision.sh
agendasaas/deploy/vps/sim/deploy.sh        # the real deploy.sh, with demo data
agendasaas/deploy/vps/sim/check.sh         # 10 checks over HTTPS, from outside
agendasaas/deploy/vps/sim/backup-check.sh  # backup, destroy, restore, compare
agendasaas/deploy/vps/sim/reboot.sh        # restart the "machine"; the stack must come back by itself
agendasaas/deploy/vps/sim/down.sh          # remove everything, including the throwaway key pair
```

The site is `https://agendasaas.localhost`. To open it in a browser, trust Caddy's local CA or accept the warning.

## On a real server

1. Create an Ubuntu 24.04 server and add your SSH key. Point a DNS `A` record (say `agenda.example.com`) to its IP.
2. Prepare it, once, as root:
   ```bash
   ssh root@SERVER 'bash -s' < agendasaas/deploy/vps/provision.sh
   ```
3. Deploy, from your machine (repeat it to update):
   ```bash
   agendasaas/deploy/vps/deploy.sh deploy@SERVER agenda.example.com
   ```
4. Check it:
   ```bash
   ADMIN_PASSWORD=$(ssh deploy@SERVER "grep '^ADMIN_PASSWORD=' agendasaas/deploy/.env | cut -d= -f2-") \
   DOMAIN=agenda.example.com SSH_TARGET=deploy@SERVER agendasaas/deploy/vps/smoke-https.sh
   ```
5. Point the mobile app at it: `--dart-define=API_BASE_URL=https://agenda.example.com`.

Ports 80 and 443 must be reachable from the internet: Let's Encrypt validates the domain through them. The admin password and the other secrets are generated on the server in `~/agendasaas/deploy/.env` and never leave it.

## Backups

| What | How |
|---|---|
| Schedule | `deploy.sh` writes a crontab line: daily at 03:00, log in `~/agendasaas/backups/backup.log` |
| By hand | `ssh deploy@SERVER agendasaas/deploy/vps/backup.sh` (run it before every update) |
| Where | `~/agendasaas/backups/agendasaas-<UTC timestamp>.dump`, mode 600, the newest 14 kept (`KEEP=30` to change) |
| Restore | `ssh deploy@SERVER agendasaas/deploy/vps/restore.sh ~/agendasaas/backups/<file>.dump` (stops the API, **replaces all data**, starts the API) |
| Off the server | `scp deploy@SERVER:agendasaas/backups/<file>.dump .` or a scheduled `rsync` to another machine: **a backup on the same disk dies with the server** |

A backup that was never restored is a hope, not a backup: run `restore.sh` on a spare server once before you need it.

## Troubleshooting

| Symptom | Cause and fix |
|---|---|
| Caddy keeps retrying and the site shows a certificate error | The domain does not point to this server yet, or port 80/443 is closed. `docker compose logs caddy` on the server shows the ACME error. |
| `docker compose up --wait` exits with an error although everything runs | The one-shot `bootstrap` container exits by design. `deploy.sh` waits only for `db api web caddy`. |
| Reprovisioning cut my SSH session | Never `pkill sshd`: it also kills the process that carries your session. Reload with `systemctl reload ssh`. |
| Passwords changed after redeploying | They do not: the secrets file is created only if missing. To rotate, delete it and also remove the database volume (`down -v`), or Postgres keeps the old password. |
| `restore.sh` fails halfway | The API stays stopped on purpose. Fix the cause and run it again: it replaces the data each time. |

## Known limits

- SSH host keys are not pinned in the simulation (the container is recreated every time). On a real server keep `StrictHostKeyChecking` at its default and verify the fingerprint your provider shows.
- Images are built on your machine. A CI that publishes images to a registry would replace the `docker save | docker load` step.
- No log shipping and no off-server copy of the backups.
- Customers have no email verification (MVP) and `/api/register` is open: see `agendasaas/README.md` before real customers use it.
