#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
test "$(id -u)" = 0 || { echo 'Run with sudo'; exit 1; }
test -d /home/gnorw/cybercore/.git
bash -n update.sh
install -D -m 0755 update.sh /usr/local/libexec/cybercore-update
install -m 0644 cybercore-deploy.{service,timer} /etc/systemd/system/
systemd-analyze verify /etc/systemd/system/cybercore-deploy.{service,timer}
systemctl daemon-reload
systemctl enable --now cybercore-deploy.timer
systemctl start --no-block cybercore-deploy.service
systemctl list-timers cybercore-deploy.timer --no-pager
