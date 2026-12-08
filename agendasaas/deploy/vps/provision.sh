#!/usr/bin/env bash
# Prepares a fresh Ubuntu 24.04 server. Run it ON the server, as root, once:
#   ssh root@SERVER 'bash -s' < agendasaas/deploy/vps/provision.sh
# It installs Docker, creates the unprivileged "deploy" user (same SSH key as root), turns on the firewall
# (22, 80, 443) and disables password and root SSH logins. Running it again is safe.
# SIMULATION=1 (used by agendasaas/deploy/vps/sim) skips what a container cannot do and says so.
set -euo pipefail
[ "$(id -u)" = 0 ] || { echo "Run this as root." >&2; exit 1; }
DEPLOY_USER="${DEPLOY_USER:-deploy}"
export DEBIAN_FRONTEND=noninteractive

echo "==> packages"
apt-get update -qq
apt-get install -y -qq --no-install-recommends ca-certificates curl openssl docker.io docker-compose-v2 ufw cron

echo "==> user $DEPLOY_USER"
id "$DEPLOY_USER" > /dev/null 2>&1 || adduser --disabled-password --gecos "" "$DEPLOY_USER"
usermod -aG docker "$DEPLOY_USER"
install -d -m 700 -o "$DEPLOY_USER" -g "$DEPLOY_USER" "/home/$DEPLOY_USER/.ssh"
[ -s /root/.ssh/authorized_keys ] || { echo "root has no authorized_keys: refusing to lock password logins out." >&2; exit 1; }
install -m 600 -o "$DEPLOY_USER" -g "$DEPLOY_USER" /root/.ssh/authorized_keys "/home/$DEPLOY_USER/.ssh/authorized_keys"

echo "==> ssh hardening"
cat > /etc/ssh/sshd_config.d/99-hardening.conf <<'EOF'
PasswordAuthentication no
PermitRootLogin no
EOF
sshd -t
# Reload only: the connection that runs this script stays open. Without systemd, signal the MASTER sshd by its
# pid file: "pkill sshd" would also kill the child process that carries this very session.
systemctl reload ssh 2> /dev/null || kill -HUP "$(cat /run/sshd.pid)"

echo "==> docker"
# Without limits the container logs grow until the disk is full.
if [ ! -f /etc/docker/daemon.json ]; then
  install -d -m 755 /etc/docker
  cat > /etc/docker/daemon.json <<'EOF'
{
  "log-driver": "json-file",
  "log-opts": { "max-size": "10m", "max-file": "5" }
}
EOF
  systemctl restart docker 2> /dev/null || true
fi
systemctl enable --now docker 2> /dev/null || echo "no systemd here: start dockerd yourself"

echo "==> firewall"
if [ "${SIMULATION:-0}" = 1 ]; then
  echo "SIMULATION: ufw not enabled (a container has no firewall of its own). Not verified here."
else
  ufw allow 22/tcp
  ufw allow 80/tcp
  ufw allow 443/tcp
  ufw --force enable
fi
echo "Provisioned. Next: agendasaas/deploy/vps/deploy.sh $DEPLOY_USER@<server> <domain>"
