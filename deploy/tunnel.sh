#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
umask 077

init() {
  if [[ -e .env ]]; then
    grep -qx 'COMPOSE_FILE=compose.yaml:compose.tunnel.yaml' .env ||
      { echo 'Уже есть .env для другого способа запуска. Файл не изменён.' >&2; exit 1; }
    return
  fi
  local tmp
  tmp=$(mktemp .env.XXXXXXXX)
  {
    echo 'COMPOSE_FILE=compose.yaml:compose.tunnel.yaml'
    echo 'DOMAIN=:80'
    echo "TUNNEL_UID=$(id -u)"
    echo "TUNNEL_GID=$(id -g)"
    printf 'POSTGRES_PASSWORD='
    openssl rand -hex 24
    printf 'DB_PASSWORD='
    openssl rand -hex 24
    echo 'ADMIN_EMAIL=admin@cybercore.test'
    printf 'ADMIN_PASSWORD='
    openssl rand -hex 20
  } > "$tmp"
  mv "$tmp" .env
  echo 'Создан .env с отдельными паролями и первоначальным администратором.'
}

compose() {
  "${docker_cmd[@]}" compose -f compose.yaml -f compose.tunnel.yaml "$@"
}

check() {
  for attempt in {1..45}; do
    if compose exec -T web wget -T 5 -qO- http://web:80/api/session </dev/null | grep -q '"csrfToken"'; then
      compose exec -T web wget -T 5 -qO- http://web:80/bookings </dev/null | grep -q 'id="root"'
      echo 'Интерфейс и API доступны внутри Docker.'
      return
    fi
    sleep 2
  done
  echo 'API не ответил. Проверьте docker compose logs api web db.' >&2
  exit 1
}

init
if [[ ${1:-} == init ]]; then exit 0; fi
if ! command -v docker >/dev/null; then
  echo 'Установите docker.io docker-compose-v2 docker-buildx.' >&2
  exit 1
fi
docker_cmd=(docker)
if ! docker info >/dev/null 2>&1; then
  sudo -v
  docker_cmd=(sudo docker)
fi
compose config --quiet
case ${1:-start} in
  start)
    compose up -d --build db api web
    check
    if [[ -s .tunnel-token ]]; then compose up -d cloudflared; fi
    ;;
  connect)
    check
    read -rs -p 'Вставьте только токен Cloudflare Tunnel и нажмите Enter: ' token
    echo
    [[ $token =~ ^[A-Za-z0-9_+/=-]{40,}$ ]] ||
      { echo 'Нужен токен после --token, без команды и пробелов.' >&2; exit 1; }
    tmp=$(mktemp .tunnel-token.XXXXXXXX)
    printf '%s' "$token" > "$tmp"
    unset token
    mv "$tmp" .tunnel-token
    compose up -d --force-recreate --no-deps cloudflared
    ;;
  status)
    compose --profile tunnel ps
    check
    ;;
  disconnect)
    compose stop cloudflared
    echo 'Туннель остановлен. Для постоянного отключения удалите маршрут в Cloudflare.'
    ;;
  *) echo 'Использование: bash deploy/tunnel.sh init|start|connect|status|disconnect' >&2; exit 2 ;;
esac
