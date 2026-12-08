# Deploy to a server with HTTPS

Same stack as `deploy/compose.yaml`, plus Caddy in front: it gets the certificate, redirects http to https and is the only thing that listens on the server. No registry needed: images travel over SSH.

## What was verified, and what was not

The deployment was run end to end against a **simulated server** (an Ubuntu 24.04 container with its own Docker daemon, Docker 29.1.3 and Compose 2.40.3 installed by `provision.sh`). It was **not** run on a real VPS.

| Verified in the simulation | NOT verified (needs a real server) |
|---|---|
| `provision.sh`: Docker install, `deploy` user, SSH key copy, SSH hardening | Firewall (`ufw`): skipped in the simulation, the container has none |
| `deploy.sh`: build, copy over SSH, secrets created once, stack up | A real DNS record pointing to the server |
| Caddy serves HTTPS, http redirects to https, HSTS header | The Let's Encrypt certificate: the simulation uses Caddy's local CA, so issuance, rate limits and renewal are untested |
| Only Caddy publishes ports; secrets file is mode 600 | Network, disk and memory limits of a small VPS |
| Update (second deploy) keeps secrets and data; stack returns after a reboot | Provider-specific behavior (cloud firewall, IPv6, reverse DNS) |
| Encrypted backup before an update, copy off the server, restore after losing data | The daily 03:00 backup: the line is installed, but the simulation runs no cron daemon |
| The monitor alerts when the database dies and again when it recovers | A monitor running on another network, and a real alert channel |

## Try it without a server

Needs Docker and about 3 GB of free disk. The first run downloads packages and images.

```bash
deploy/vps/sim/up.sh        # a fresh "server", provisioned with the real provision.sh
deploy/vps/sim/deploy.sh    # the real deploy.sh, with demo data
deploy/vps/sim/check.sh     # 11 checks over HTTPS, from outside
deploy/vps/sim/reboot.sh    # restart the "machine"; the stack must come back by itself
deploy/vps/sim/drill.sh     # backup, restore and monitor drill (see below)
deploy/vps/sim/safety.sh    # updates, backups and restores that fail halfway (needs BACKUP_KEY)
deploy/vps/sim/incidents.sh # broken version, dead process, leaked secrets, log limits, password guessing
deploy/vps/sim/down.sh      # remove everything, including the throwaway key pair
```

The site is `https://dentalturnos.localhost`. To open it in a browser, trust Caddy's local CA or accept the warning.

## On a real server

1. Create an Ubuntu 24.04 server and add your SSH key. Point a DNS `A` record (say `app.example.com`) to its IP.
2. Prepare it, once, as root:
   ```bash
   ssh root@SERVER 'bash -s' < deploy/vps/provision.sh
   ```
3. Deploy, from your machine (repeat it to update):
   ```bash
   deploy/vps/deploy.sh deploy@SERVER app.example.com
   ```
4. Check it:
   ```bash
   ADMIN_PASSWORD=$(ssh deploy@SERVER "grep '^ADMIN_PASSWORD=' dentalturnos/deploy/.env | cut -d= -f2-") \
   DOMAIN=app.example.com SSH_TARGET=deploy@SERVER deploy/vps/smoke-https.sh
   ```

Ports 80 and 443 must be reachable from the internet: Let's Encrypt validates the domain through them. The admin password and the other secrets are generated on the server in `~/dentalturnos/deploy/.env` and never leave it.

## Troubleshooting

| Symptom | Cause and fix |
|---|---|
| Caddy keeps retrying and the site shows a certificate error | The domain does not point to this server yet, or port 80/443 is closed. `docker compose logs caddy` on the server shows the ACME error. |
| `docker compose up --wait` exits with an error although everything runs | The one-shot `bootstrap` container exits by design. `deploy.sh` waits only for `db api web caddy`. |
| Signing in answers 429 | Five wrong passwords for an account, or twenty from one address, block it for fifteen minutes. The counts reset when the API restarts. |
| Reprovisioning cut my SSH session | Never `pkill sshd`: it also kills the process that carries your session. Reload with `systemctl reload ssh`. |
| Passwords changed after redeploying | They do not: the secrets file is created only if missing. To rotate, run `vps/rotate-secrets.sh` on the server: it changes the password inside Postgres too, and keeps the data. |

## Known limits

- SSH host keys are not pinned in the simulation (the container is recreated every time). On a real server keep `StrictHostKeyChecking` at its default and verify the fingerprint your provider shows.
- Images are built on your machine. A CI that publishes images to a registry would replace the `docker save | docker load` step.
- No log shipping: logs stay on the server and are lost with it.
- Backups are copied off the server only when you run (or schedule) `fetch-backups.sh`. The time since the last
  copy is the data you can lose.
- The monitor needs a second machine. A hosted uptime service pointed at `/management/health` does the same job.

## Going back to a previous version

`deploy.sh` tags the images with the Git commit and the server keeps the last three.

```bash
deploy/vps/rollback.sh deploy@SERVER          # list versions
deploy/vps/rollback.sh deploy@SERVER 1a2b3c4  # start that one
```

Only the images change. Migrations applied by the newer version stay in the database: if the older version cannot work
with that schema, restore a backup instead.

## Logs

`provision.sh` limits each container to five log files of 10 MB. On a server provisioned before that, create
`/etc/docker/daemon.json` the same way, restart Docker and recreate the containers.

## Backups

The server encrypts with a public key and cannot read its own backups. Create the pair once, on your machine, and
keep a second copy of the private key somewhere safe: without it the backups are useless.

```bash
deploy/ops/keygen.sh ~/dentalturnos-backup.key
BACKUP_RECIPIENT_FILE=~/dentalturnos-backup.key.pub deploy/vps/deploy.sh deploy@SERVER app.example.com
```

From then on every update backs the database up first, and the server schedules one at 03:00. Take the copies
elsewhere, and prove they restore:

```bash
deploy/ops/fetch-backups.sh deploy@SERVER ~/dentalturnos-backups
deploy/ops/verify-backup.sh ~/dentalturnos-backup.key ~/dentalturnos-backups/<file>.dump.age
```

To replace the server's data with a backup (it saves the current data first):

```bash
CONFIRM=yes deploy/ops/restore.sh deploy@SERVER ~/dentalturnos-backup.key ~/dentalturnos-backups/<file>.dump.age
```

On a server provisioned before this, run `provision.sh` again: it installs `age` and `cron`.

## Monitoring

`/management/health` is public and only says `UP` or `DOWN`, database included. Run the check from another machine:

```bash
deploy/ops/watch.sh app.example.com
```

It alerts once after three failed checks and once on recovery; `ALERT_CMD` chooses where the message goes.

## Rehearse it

With the simulated server running and deployed with a backup key:

```bash
BACKUP_KEY=~/dentalturnos-backup.key deploy/vps/sim/drill.sh
```

## Rotate the secrets

If the database password or the session signing key may have leaked, run on the server:

```bash
dentalturnos/deploy/vps/rotate-secrets.sh
```

Every open session ends and the API restarts. The data stays.
