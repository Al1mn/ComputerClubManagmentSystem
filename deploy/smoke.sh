#!/bin/sh
# Local CI only. Caddy uses its private CA for localhost.
set -eu
url=https://localhost
curl -kfsS --retry 25 --retry-delay 3 --retry-all-errors --max-time 8 "$url/api/session" | grep -q '"csrfToken"'
curl -kfsS "$url/history" | grep -q 'id="root"'
test "$(curl -ksS -o /dev/null -w '%{http_code}' "$url/api/dashboard")" = 401
docker compose exec -T db psql -U postgres -d cybercore -Atc 'SELECT count(*) FROM computer' | grep -qx 16
for path in users chat; do
  curl -kfsS "$url/$path" | grep -q 'id="root"'
  test "$(curl -ksS -o /dev/null -w '%{http_code}' "$url/api/admin/$path")" = 401
done
test "$(curl -ksS -o /dev/null -w '%{http_code}' "$url/api/customer/chat")" = 401
