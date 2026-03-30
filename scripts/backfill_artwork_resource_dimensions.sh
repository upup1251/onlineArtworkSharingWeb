#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
SCRIPT_FILE="$ROOT_DIR/scripts/backfill_artwork_resource_dimensions.py"

DB_HOST="${DB_HOST:-127.0.0.1}"
DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-art}"
DB_USER="${DB_USER:-root}"
DB_PASSWORD="${DB_PASSWORD:-tianqi985}"
RESOURCE_DIR="${RESOURCE_DIR:-/Users/upupup/project/java/artworkResource}"

echo "Backfilling artwork resource dimensions from ${RESOURCE_DIR}"
echo "Target database: ${DB_USER}@${DB_HOST}:${DB_PORT}/${DB_NAME}"

DB_HOST="${DB_HOST}" \
DB_PORT="${DB_PORT}" \
DB_NAME="${DB_NAME}" \
DB_USER="${DB_USER}" \
DB_PASSWORD="${DB_PASSWORD}" \
RESOURCE_DIR="${RESOURCE_DIR}" \
python3 "${SCRIPT_FILE}"
