# A fresh Ubuntu 24.04 "server": only SSH, like a new VPS from a provider. Docker is NOT here:
# provision.sh installs it, so the simulation exercises the same steps as a real server.
FROM ubuntu:24.04
RUN apt-get update \
 && apt-get install -y --no-install-recommends openssh-server sudo ca-certificates curl iproute2 iptables procps \
 && rm -rf /var/lib/apt/lists/* \
 && mkdir -p /run/sshd /root/.ssh \
 && chmod 700 /root/.ssh
COPY entrypoint.sh /entrypoint.sh
RUN chmod 755 /entrypoint.sh
EXPOSE 22
ENTRYPOINT ["/entrypoint.sh"]
