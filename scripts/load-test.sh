#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
COUNT="${COUNT:-500}"
START=$(date +%s)

for i in $(seq 1 "$COUNT"); do
  curl -s -o /dev/null -X POST "$BASE_URL/api/jobs" \
    -H "Content-Type: application/json" \
    -d "{\"name\":\"email\",\"payload\":\"user-$i\",\"scheduleType\":\"IMMEDIATE\",\"maxRetries\":3}"
done

END=$(date +%s)
echo "Submitted $COUNT jobs in $((END-START))s"
echo "Check status: curl '$BASE_URL/api/jobs?size=1'"
