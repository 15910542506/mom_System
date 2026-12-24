#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT"
DB_NAME="mom_host_it"
MYSQL_HOST="${MYSQL_HOST:-127.0.0.1}"
MYSQL_PORT="${MYSQL_PORT:-3306}"
MYSQL_USER="${MYSQL_USER:-root}"
MYSQL_PASSWORD="${MYSQL_PASSWORD:?MYSQL_PASSWORD is required}"
REDIS_HOST="${REDIS_HOST:-127.0.0.1}"
REDIS_PORT="${REDIS_PORT:-6379}"
REDIS_PASSWORD="${REDIS_PASSWORD:-}"
JAR="$ROOT/framework/ruoyi-vue-plus/ruoyi-admin/target/ruoyi-admin.jar"
LOG="/tmp/mom-admin-java17-runtime.log"
PID_FILE="/tmp/mom-admin-java17-runtime.pid"

mysql_cmd() {
  MYSQL_PWD="$MYSQL_PASSWORD" mysql --host="$MYSQL_HOST" --port="$MYSQL_PORT" --user="$MYSQL_USER" "$@"
}

test -f "$JAR" || { echo "Admin executable JAR missing: $JAR" >&2; exit 1; }

for attempt in $(seq 1 60); do
  if mysql_cmd -e "SELECT 1" >/dev/null 2>&1; then break; fi
  if [ "$attempt" -eq 60 ]; then echo "MySQL did not become ready" >&2; exit 1; fi
  sleep 2
done
mysql_cmd -e "CREATE DATABASE IF NOT EXISTS \`$DB_NAME\` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci"

mysql_cmd "$DB_NAME" < framework/ruoyi-vue-plus/script/sql/ry_vue.sql
mysql_cmd "$DB_NAME" < framework/ruoyi-vue-plus/script/sql/ry_workflow.sql
for migration in \
  V001__mom_platform_base.sql \
  V002__warm_flow_tenant_extension.sql \
  V003__warm_flow_global_catalogs.sql \
  V004__workflow_action_audit.sql \
  V005__workflow_instance_action_audit.sql \
  V006__workflow_start_action_audit.sql \
  V009__manufacturing_inventory_foundation.sql \
  V010__inventory_movement_idempotency_lock.sql \
  V011__supplier_purchase_order_receiving.sql \
  V015__sales_production_work_execution.sql \
  V017__quality_inspection_and_nonconformance.sql \
  V019__manufacturing_execution_trace.sql \
  V020__work_order_material_issue_return_lot.sql \
  V021__work_order_wip_transfer.sql \
  V022__quality_rework_work_order_link.sql \
  V023__finished_goods_receipt_and_sales_shipment.sql; do
  mysql_cmd "$DB_NAME" < "db/migration/$migration"
done
mysql_cmd "$DB_NAME" < db/integration/V001__ruoyi_mom_api_docs_menu.sql
mysql_cmd "$DB_NAME" < db/integration/V002__ruoyi_mom_master_data_menu.sql

for attempt in $(seq 1 60); do
  if { if [ -n "$REDIS_PASSWORD" ]; then REDISCLI_AUTH="$REDIS_PASSWORD" redis-cli -h "$REDIS_HOST" -p "$REDIS_PORT" ping; else redis-cli -h "$REDIS_HOST" -p "$REDIS_PORT" ping; fi; } 2>/dev/null | grep -q PONG; then break; fi
  if [ "$attempt" -eq 60 ]; then echo "Redis did not become ready" >&2; exit 1; fi
  sleep 2
done

java -jar "$JAR" \
  --spring.profiles.active=dev \
  --server.port=8080 \
  --spring.datasource.dynamic.datasource.master.url="jdbc:mysql://$MYSQL_HOST:$MYSQL_PORT/$DB_NAME?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&nullCatalogMeansCurrent=true" \
  --spring.datasource.dynamic.datasource.master.username="$MYSQL_USER" \
  --spring.datasource.dynamic.datasource.master.password="$MYSQL_PASSWORD" \
  --spring.data.redis.host="$REDIS_HOST" \
  --spring.data.redis.port="$REDIS_PORT" \
  --spring.data.redis.password="$REDIS_PASSWORD" \
  --captcha.enable=false \
  --liteflow.enable-virtual-thread=false \
  --warm-flow.timer-enabled=false >"$LOG" 2>&1 &
echo $! > "$PID_FILE"
trap 'kill "$(cat "$PID_FILE")" 2>/dev/null || true' EXIT

for attempt in $(seq 1 90); do
  if ! kill -0 "$(cat "$PID_FILE")" 2>/dev/null; then
    cat "$LOG"
    echo "RuoYi Admin exited before becoming ready" >&2
    exit 1
  fi
  if curl -fsS http://127.0.0.1:8080/actuator/health >/tmp/mom-admin-health.json 2>/dev/null; then
    break
  fi
  if [ "$attempt" -eq 90 ]; then
    cat "$LOG"
    echo "RuoYi Admin did not expose a healthy actuator endpoint" >&2
    exit 1
  fi
  sleep 3
done

# The upstream SQL seeds the test account (password 666666) and the PC password client.
login_status="$(curl -sS -o /tmp/mom-admin-login.json -w '%{http_code}' \
  -H 'Content-Type: application/json' \
  -X POST http://127.0.0.1:8080/auth/login \
  --data '{"clientId":"e5cd7e4891bf95d1d19206ce24a7b32e","grantType":"password","username":"test","password":"666666"}')"
if [ "$login_status" != "200" ]; then
  cat /tmp/mom-admin-login.json
  cat "$LOG"
  echo "RuoYi password login failed with HTTP $login_status" >&2
  exit 1
fi
python3 - <<'PY'
import json
from pathlib import Path
payload = json.loads(Path("/tmp/mom-admin-login.json").read_text())
data = payload.get("data") or {}
token = data.get("accessToken") or data.get("access_token")
if not token:
    raise SystemExit(f"Login response did not contain an access token: {payload}")
print("Verified Java 17 Admin runtime: actuator healthy and seeded test user authenticated successfully.")
PY
