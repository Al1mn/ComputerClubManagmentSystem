#!/usr/bin/env bash
# Executed by systemd in the Ubuntu checkout. Only deploy commits approved by CI.
set -euo pipefail
umask 077
state=${STATE_DIRECTORY:?Run via cybercore-deploy.service}
repo=https://github.com/Al1mn/ComputerClubManagmentSystem.git
ref=refs/heads/deploy/production
export GIT_TERMINAL_PROMPT=0 DOCKER_CONFIG="$state/docker"
mkdir -p "$DOCKER_CONFIG"
exec 9>"$state/lock"
flock -n 9 || exit 0
[[ ! -f "$state/paused" ]] || exit 0

remote_version() {
  git ls-remote "$repo" "$ref" | cut -f1
}
target=$(remote_version)
[[ -n "$target" ]] || exit 0
[[ "$target" =~ ^[0-9a-f]{40}$ ]]
if [[ -f "$state/current" && $(<"$state/current") == "$target" ]]; then exit 0; fi
if [[ -f "$state/failed" && $(<"$state/failed") == "$target" ]]; then exit 0; fi

echo "Preparing $target"
git fetch --quiet --no-tags "$repo" refs/heads/main:refs/remotes/origin/main "$ref:refs/remotes/origin/deploy/production"
[[ $(git rev-parse origin/deploy/production) == "$target" ]] || exit 0
git merge-base --is-ancestor "$target" origin/main
git merge-base --is-ancestor HEAD "$target"
[[ $(git branch --show-current) == main ]]
git diff --quiet && git diff --cached --quiet || { echo "Tracked local changes; stopping."; exit 1; }
test -s .env
test -s .tunnel-token

compose() {
  docker compose --project-name cybercore --env-file "$PWD/.env" -f compose.yaml -f compose.tunnel.yaml "$@"
}
healthy() {
  for attempt in {1..45}; do
    if compose exec -T web wget -T 4 -qO- http://web/api/session | grep -q '"csrfToken"' &&
       compose exec -T web wget -T 4 -qO- http://web/bookings | grep -q 'id="root"'; then
      return 0
    fi
    sleep 2
  done
  return 1
}

# Build only tracked files. Keep the currently running images for recovery.
stage=$(mktemp -d "$state/build.XXXXXXXX")
trap 'rm -rf -- "$stage"' EXIT
git archive "$target" | tar -x -C "$stage"
for service in api web; do
  cid=$(compose ps -q "$service")
  image=$(docker inspect --format '{{.Image}}' "$cid")
  docker tag "$image" "cybercore-$service:previous"
done
docker compose --project-name cybercore --env-file "$PWD/.env" \
  -f "$stage/compose.yaml" -f "$stage/compose.tunnel.yaml" build api web
if [[ $(remote_version) != "$target" ]]; then
  echo "Superseded during build; skipping switch."
  exit 0
fi

# Do not stop PostgreSQL or the tunnel. Never roll back database data.
git merge --ff-only "$target"
if compose up -d --no-build --no-deps api web && healthy; then
  echo "$target" > "$state/current.tmp"
  mv "$state/current.tmp" "$state/current"
  echo "Running $target; API and frontend healthy"
else
  echo "$target" > "$state/failed"
  echo "Health check failed; restoring previous images"
  for service in api web; do
    docker tag "cybercore-$service:previous" "cybercore-$service:latest"
  done
  compose up -d --no-build --no-deps api web
  healthy && echo "Previous images healthy"
  exit 1
fi
