#!/usr/bin/env python3

import hashlib
import os
import subprocess
import sys
from pathlib import Path


DB_HOST = os.environ.get("DB_HOST", "127.0.0.1")
DB_PORT = os.environ.get("DB_PORT", "3306")
DB_NAME = os.environ.get("DB_NAME", "art")
DB_USER = os.environ.get("DB_USER", "root")
DB_PASSWORD = os.environ.get("DB_PASSWORD", "tianqi985")
RESOURCE_DIR = Path(os.environ.get("RESOURCE_DIR", "/Users/upupup/project/java/artworkResource"))


def run_mysql_query(sql: str) -> str:
    command = [
        "mysql",
        f"-h{DB_HOST}",
        f"-P{DB_PORT}",
        f"-u{DB_USER}",
        f"-p{DB_PASSWORD}",
        "-N",
        "-B",
        "-e",
        sql,
        DB_NAME,
    ]
    result = subprocess.run(command, capture_output=True, text=True)
    if result.returncode != 0:
        sys.stderr.write(result.stderr)
        raise SystemExit(result.returncode)
    return result.stdout


def sha256_file(file_path: Path) -> str:
    digest = hashlib.sha256()
    with file_path.open("rb") as file:
        for chunk in iter(lambda: file.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> int:
    query = (
        "SELECT id, resource_url "
        "FROM artwork_resource "
        "WHERE resource_url IS NOT NULL "
        "AND resource_url <> '' "
        "AND (file_hash IS NULL OR file_hash = '') "
        "ORDER BY id"
    )
    output = run_mysql_query(query)
    rows = [line.split("\t", 1) for line in output.splitlines() if line.strip()]

    if not rows:
        print("No artwork resources need hash backfill.")
        return 0

    updates = []
    missing_files = []

    for resource_id, resource_url in rows:
        file_path = RESOURCE_DIR / resource_url
        if not file_path.exists() or not file_path.is_file():
            missing_files.append((resource_id, resource_url))
            continue
        file_hash = sha256_file(file_path)
        updates.append(f"UPDATE artwork_resource SET file_hash = '{file_hash}' WHERE id = {resource_id};")

    if updates:
        sql = "START TRANSACTION;\n" + "\n".join(updates) + "\nCOMMIT;\n"
        run_mysql_query(sql)

    print(f"Backfilled file hashes: {len(updates)}")
    print(f"Missing local files: {len(missing_files)}")
    if missing_files:
        print("Missing entries:")
        for resource_id, resource_url in missing_files[:20]:
            print(f"  id={resource_id} resource_url={resource_url}")
        if len(missing_files) > 20:
            print(f"  ... and {len(missing_files) - 20} more")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
