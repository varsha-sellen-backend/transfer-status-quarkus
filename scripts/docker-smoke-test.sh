#!/usr/bin/env bash
# Criterion 9 smoke test: runs the service in JVM mode in Docker, next to
# PostgreSQL and Kafka from docker-compose.yml, and checks it end to end.
# Usage: scripts/docker-smoke-test.sh   (needs Docker with the compose plugin)
# Images can be swapped for mirrors with POSTGRES_IMAGE, KAFKA_IMAGE and
# BASE_IMAGE (see docker-compose.yml).
set -euo pipefail
cd "$(dirname "$0")/.."

compose() { docker compose -p transfer-status-smoke "$@"; }
cleanup() { compose down -v --remove-orphans >/dev/null 2>&1 || true; }
trap cleanup EXIT

./mvnw -B -q package -DskipTests
compose up -d --build --wait

echo "Readiness:"
curl -fsS http://localhost:8080/q/health/ready
echo

id="smoke-$(date +%s)"
event="{\"type\":\"TransferCreated\",\"transferId\":\"$id\",\"version\":1,\"amount\":42.00,\"currency\":\"EUR\",\"occurredAt\":\"2026-12-01T09:00:00Z\"}"
printf '%s|%s\n' "$id" "$event" | compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server kafka:9092 --topic transfers.events \
  --reader-property parse.key=true --reader-property key.separator='|'

for _ in $(seq 1 30); do
  if body=$(curl -sS "http://localhost:8080/transfers/$id"); then
    if grep -q '"status":"CREATED"' <<<"$body"; then
      echo "GET /transfers/$id -> $body"
      echo "SMOKE TEST PASSED"
      exit 0
    fi
  fi
  sleep 1
done
echo "SMOKE TEST FAILED: transfer $id never appeared" >&2
compose logs app | tail -50 >&2
exit 1
