#!/bin/sh
# What a provider's image does on boot: install the owner's public key, generate host keys, start sshd.
# A real server also has systemd start dockerd; a container has none, so the dockerd of a rebooted
# "server" is started by sim/up.sh and sim/reboot.sh.
set -e
[ -n "${PUBKEY:-}" ] && printf '%s\n' "$PUBKEY" > /root/.ssh/authorized_keys && chmod 600 /root/.ssh/authorized_keys
ssh-keygen -A > /dev/null
exec /usr/sbin/sshd -D -e
