#!/usr/bin/env bash
# CI only. No Cloudflare account or real token is needed.
set -euo pipefail
export COMPOSE_FILE=compose.yaml:compose.tunnel.yaml
docker compose --profile tunnel config --format json | python3 -c '
import json, sys
services = json.load(sys.stdin)["services"]
assert not any(service.get("ports") for service in services.values())
assert services["web"]["environment"]["DOMAIN"] == ":80"
assert set(services["cloudflared"]["networks"]) == {"edge"}
assert set(services["web"]["networks"]) == {"edge", "web"}
'
bash deploy/tunnel.sh start
docker compose exec -T web wget -qO- http://web:80/history | grep -q 'id="root"'
docker compose exec -T db psql -U postgres -d cybercore -Atc 'SELECT count(*) FROM computer' | grep -qx 16
# Verify this connector supports token files without connecting to Cloudflare.
image=$(docker compose --profile tunnel config --format json | python3 -c 'import json,sys; print(json.load(sys.stdin)["services"]["cloudflared"]["image"])')
docker run --rm "$image" tunnel run --help > "$RUNNER_TEMP/tunnel-help" 2>&1
grep -q -- '--token-file' "$RUNNER_TEMP/tunnel-help"
