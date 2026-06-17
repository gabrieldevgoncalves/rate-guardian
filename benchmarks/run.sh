#!/usr/bin/env bash
set -euo pipefail

VUS="${VUS:-50}"
DURATION="${DURATION:-30s}"
DIR="$(cd "$(dirname "$0")" && pwd)"

if command -v k6 >/dev/null 2>&1; then
  BASE="${BASE:-http://localhost:8080}"
  run() {
    echo
    echo "=================================================================="
    echo " ${1}  ->  ${BASE}${2}"
    echo "=================================================================="
    TARGET="${BASE}${2}" VUS="${VUS}" DURATION="${DURATION}" k6 run "${DIR}/load.js"
  }
else
  BASE="${BASE:-http://host.docker.internal:8080}"
  run() {
    echo
    echo "=================================================================="
    echo " ${1}  ->  ${BASE}${2}"
    echo "=================================================================="
    docker run --rm -i \
      -e TARGET="${BASE}${2}" -e VUS="${VUS}" -e DURATION="${DURATION}" \
      grafana/k6 run - < "${DIR}/load.js"
  }
fi

run "baseline (no guardian)" "/api/bench/unguarded"
run "guarded (rate-guardian)" "/api/bench/guarded"
