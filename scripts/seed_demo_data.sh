#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
SQL_FILE="$ROOT_DIR/scripts/seed_demo_data.sql"
GENERATOR_FILE="$ROOT_DIR/scripts/generate_seed_demo_sql.py"

DB_HOST="${DB_HOST:-127.0.0.1}"
DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-art}"
DB_USER="${DB_USER:-root}"
DB_PASSWORD="${DB_PASSWORD:-tianqi985}"

echo "Seeding demo users and artworks into ${DB_USER}@${DB_HOST}:${DB_PORT}/${DB_NAME}"
if [[ -f "${GENERATOR_FILE}" ]]; then
  python3 "${GENERATOR_FILE}" | mysql \
    -h"${DB_HOST}" \
    -P"${DB_PORT}" \
    -u"${DB_USER}" \
    -p"${DB_PASSWORD}" \
    "${DB_NAME}"
else
  mysql \
    -h"${DB_HOST}" \
    -P"${DB_PORT}" \
    -u"${DB_USER}" \
    -p"${DB_PASSWORD}" \
    "${DB_NAME}" < "${SQL_FILE}"
fi

echo "Done."
echo "Demo accounts:"
echo "  seed_aurora / 123456"
echo "  seed_mori   / 123456"
echo "  seed_echo   / 123456"
echo "  seed_iris   / 123456"
echo "  seed_orbit  / 123456"
echo "  seed_nova   / 123456"
echo "  seed_kite   / 123456"
echo "  seed_lumen  / 123456"
echo "  seed_yuki   / 123456"
echo "  seed_reed   / 123456"
