#!/usr/bin/env python3

import os
import subprocess
import sys
from pathlib import Path
from typing import Optional, Tuple

from PIL import Image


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


def read_image_size(file_path: Path) -> Optional[Tuple[int, int]]:
    try:
        with Image.open(file_path) as image:
            width, height = image.size
            if width > 0 and height > 0:
                return width, height
    except Exception:
        return None
    return None


def escape_sql(value: str) -> str:
    return value.replace("\\", "\\\\").replace("'", "\\'")


def main() -> int:
    query = (
        "SELECT id, resource_url, type "
        "FROM artwork_resource "
        "WHERE resource_url IS NOT NULL "
        "AND resource_url <> '' "
        "AND type = 0 "
        "AND (media_width IS NULL OR media_width <= 0 OR media_height IS NULL OR media_height <= 0) "
        "ORDER BY id"
    )
    output = run_mysql_query(query)
    rows = [line.split("\t") for line in output.splitlines() if line.strip()]

    if not rows:
        print("No artwork resources need dimension backfill.")
        return 0

    updates = []
    missing_files = []
    unsupported_files = []

    for resource_id, resource_url, _resource_type in rows:
        file_path = RESOURCE_DIR / resource_url
        if not file_path.exists() or not file_path.is_file():
            missing_files.append((resource_id, resource_url))
            continue

        size = read_image_size(file_path)
        if not size:
            unsupported_files.append((resource_id, resource_url))
            continue

        width, height = size
        updates.append(
            f"UPDATE artwork_resource SET media_width = {width}, media_height = {height} "
            f"WHERE id = {resource_id};"
        )

    if updates:
        sql = "START TRANSACTION;\n" + "\n".join(updates) + "\nCOMMIT;\n"
        run_mysql_query(sql)

    print(f"Backfilled dimensions: {len(updates)}")
    print(f"Missing local files: {len(missing_files)}")
    print(f"Unsupported files: {len(unsupported_files)}")

    if missing_files:
        print("Missing entries:")
        for resource_id, resource_url in missing_files[:20]:
            print(f"  id={resource_id} resource_url={escape_sql(resource_url)}")
        if len(missing_files) > 20:
            print(f"  ... and {len(missing_files) - 20} more")

    if unsupported_files:
        print("Unsupported entries:")
        for resource_id, resource_url in unsupported_files[:20]:
            print(f"  id={resource_id} resource_url={escape_sql(resource_url)}")
        if len(unsupported_files) > 20:
            print(f"  ... and {len(unsupported_files) - 20} more")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
