#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

[ -f .env ] || cp .env.example .env

env_value() {
  local key="$1" fallback="$2" value
  value="$(grep -E "^${key}=" .env | tail -n1 | cut -d= -f2- || true)"
  printf '%s\n' "${value:-$fallback}"
}

APP_PORT_VALUE="$(env_value APP_PORT 8080)"
MINIO_PORT_VALUE="$(env_value MINIO_PORT 9000)"

provider="${TUNNEL_PROVIDER:-auto}"
if [ "$provider" = auto ]; then
  if curl -fsS --max-time 6 -o /dev/null https://api.trycloudflare.com/ 2>/dev/null; then
    provider=cloudflared
  else
    provider=pinggy
  fi
fi
echo "Провайдер туннеля: $provider" >&2

start_pinggy_tunnel() {
  local name="$1" port="$2"
  local log="/tmp/marketplace-${name}-tunnel.log"
  local pidfile="/tmp/marketplace-${name}-tunnel.pid"

  if [ -f "$pidfile" ]; then
    kill "$(cat "$pidfile")" 2>/dev/null || true
  fi
  rm -f "$log" "$pidfile"

  setsid nohup ssh -T -p 443 \
    -o BatchMode=yes \
    -o StrictHostKeyChecking=no \
    -o UserKnownHostsFile=/dev/null \
    -o ExitOnForwardFailure=yes \
    -o ServerAliveInterval=30 \
    -o ServerAliveCountMax=3 \
    -R0:"localhost:${port}" a.pinggy.io >"$log" 2>&1 </dev/null &
  echo $! >"$pidfile"

  local url=""
  for _ in $(seq 1 30); do
    url="$(sed -E 's/\x1b\[[0-9;]*m//g' "$log" 2>/dev/null \
      | grep -Eo 'https://[a-z0-9-]+\.(run\.pinggy-free\.link|free\.pinggy\.net)' \
      | head -n1 || true)"
    if [ -n "$url" ]; then
      printf '%s\n' "$url"
      return 0
    fi
    sleep 1
  done
  echo "Не удалось получить URL Pinggy для ${name}" >&2
  return 1
}

start_cloudflared_tunnel() {
  local service="$1" container="$2"
  docker compose --profile public up -d "$service" >&2

  local url=""
  for _ in $(seq 1 20); do
    url="$(docker logs "$container" 2>&1 \
      | grep -Eo 'https://[a-z0-9-]+\.trycloudflare\.com' \
      | head -n1 || true)"
    if [ -n "$url" ]; then
      printf '%s\n' "$url"
      return 0
    fi
    if [ "$(docker inspect -f '{{.State.Running}}' "$container" 2>/dev/null || echo false)" != "true" ]; then
      break
    fi
    sleep 1
  done
  return 1
}

docker compose up -d db redis minio

if [ "$provider" = cloudflared ]; then
  if ! MINIO_PUBLIC_URL="$(start_cloudflared_tunnel tunnel-minio marketplace-tunnel-minio)"; then
    if [ "${TUNNEL_PROVIDER:-auto}" = auto ]; then
      echo "Cloudflare Quick Tunnel недоступен, переключаюсь на Pinggy" >&2
      provider=pinggy
      docker compose --profile public rm -sf tunnel-minio >/dev/null 2>&1 || true
      MINIO_PUBLIC_URL="$(start_pinggy_tunnel minio "$MINIO_PORT_VALUE")"
    else
      echo "Не удалось запустить Cloudflare Quick Tunnel" >&2
      exit 1
    fi
  fi
else
  MINIO_PUBLIC_URL="$(start_pinggy_tunnel minio "$MINIO_PORT_VALUE")"
fi

if grep -q '^S3_PUBLIC_URL=' .env; then
  sed -i "s|^S3_PUBLIC_URL=.*|S3_PUBLIC_URL=${MINIO_PUBLIC_URL}|" .env
else
  printf '\nS3_PUBLIC_URL=%s\n' "$MINIO_PUBLIC_URL" >>.env
fi

if [ "$provider" = cloudflared ]; then
  docker compose --profile public up -d --build app tunnel-app
  APP_PUBLIC_URL="$(start_cloudflared_tunnel tunnel-app marketplace-tunnel-app)"
else
  docker compose up -d --build app
  APP_PUBLIC_URL="$(start_pinggy_tunnel app "$APP_PORT_VALUE")"
fi

for _ in $(seq 1 60); do
  if curl -fsS --max-time 3 "http://localhost:${APP_PORT_VALUE}/actuator/health" >/dev/null 2>&1; then
    break
  fi
  sleep 2
done

docker compose exec -T -e NEW_PUBLIC_URL="$MINIO_PUBLIC_URL" db \
  sh -lc 'psql -v ON_ERROR_STOP=1 -v base="$NEW_PUBLIC_URL" -U "$POSTGRES_USER" -d "$POSTGRES_DB"' \
  <scripts/update-image-base.sql >/dev/null

docker compose exec -T redis \
  sh -lc 'redis-cli -a "$REDIS_PASSWORD" --no-auth-warning FLUSHDB' >/dev/null

echo "Приложение: ${APP_PUBLIC_URL}"
echo "Swagger UI: ${APP_PUBLIC_URL}/swagger-ui.html"
echo "OpenAPI:    ${APP_PUBLIC_URL}/v3/api-docs"
echo "Фото:       ${MINIO_PUBLIC_URL}"
