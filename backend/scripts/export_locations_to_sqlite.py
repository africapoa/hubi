#!/usr/bin/env python3
"""
Export locations_search table from PostgreSQL to SQLite for offline mobile use.
"""
import os
import sqlite3
import sys
from pathlib import Path

# Add parent directory to path to import app modules
sys.path.insert(0, str(Path(__file__).parent.parent))

import psycopg2
from psycopg2.extras import RealDictCursor

# Database configuration (using Docker host IP)
PG_CONFIG = {
    "host": "172.17.0.1",  # Docker bridge IP for localhost
    "port": 5432,
    "database": "hubi",
    "user": "hubi",
    "password": "hubi_dev"
}

SQLITE_OUTPUT = Path(__file__).parent.parent / "static" / "locations.db"


def extract_district_status(district_name):
    """
    Extract district status (Municipal, Town Council, City Council) from district name.
    Returns tuple of (clean_district_name, district_status)

    Examples:
        "Ilala Municipal" -> ("Ilala", "Municipal")
        "Bagamoyo Town Council" -> ("Bagamoyo", "Town Council")
        "Dar es Salaam City Council" -> ("Dar es Salaam", "City Council")
        "Manyoni" -> ("Manyoni", None)
    """
    if not district_name:
        return district_name, None

    # Check for status suffixes
    statuses = [
        (" Municipal", "Municipal"),
        (" Town Council", "Town Council"),
        (" City Council", "City Council"),
    ]

    for suffix, status in statuses:
        if district_name.endswith(suffix):
            clean_name = district_name[:-len(suffix)].strip()
            return clean_name, status

    return district_name, None


def create_sqlite_schema(conn):
    """Create the SQLite schema matching our PostgreSQL structure"""
    cursor = conn.cursor()

    # Drop existing table if it exists
    cursor.execute("DROP TABLE IF EXISTS locations_search")

    # Create locations table
    cursor.execute("""
        CREATE TABLE locations_search (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL,
            type TEXT NOT NULL,
            admin_level TEXT,
            display_name TEXT,
            latitude REAL NOT NULL,
            longitude REAL NOT NULL,
            region_name TEXT,
            district_name TEXT,
            district_status TEXT,
            ward_name TEXT
        )
    """)

    # Create indexes for fast queries
    cursor.execute("CREATE INDEX idx_name ON locations_search(name COLLATE NOCASE)")
    cursor.execute("CREATE INDEX idx_type ON locations_search(type)")
    cursor.execute("CREATE INDEX idx_district ON locations_search(district_name COLLATE NOCASE)")
    cursor.execute("CREATE INDEX idx_region ON locations_search(region_name COLLATE NOCASE)")
    cursor.execute("CREATE INDEX idx_coords ON locations_search(latitude, longitude)")

    # Create metadata table for versioning
    cursor.execute("""
        CREATE TABLE metadata (
            key TEXT PRIMARY KEY,
            value TEXT NOT NULL
        )
    """)

    conn.commit()
    print("✓ SQLite schema created")


def export_data():
    """Export data from PostgreSQL to SQLite"""

    # Ensure static directory exists
    SQLITE_OUTPUT.parent.mkdir(exist_ok=True)

    # Remove existing SQLite database
    if SQLITE_OUTPUT.exists():
        SQLITE_OUTPUT.unlink()
        print(f"✓ Removed existing database: {SQLITE_OUTPUT}")

    # Connect to PostgreSQL
    print("Connecting to PostgreSQL...")
    pg_conn = psycopg2.connect(**PG_CONFIG)
    pg_cursor = pg_conn.cursor(cursor_factory=RealDictCursor)

    # Connect to SQLite
    print(f"Creating SQLite database: {SQLITE_OUTPUT}")
    sqlite_conn = sqlite3.connect(str(SQLITE_OUTPUT))

    # Create schema
    create_sqlite_schema(sqlite_conn)

    # Fetch all data from PostgreSQL
    print("Fetching data from PostgreSQL...")
    pg_cursor.execute("""
        SELECT
            name,
            type,
            admin_level,
            display_name,
            latitude,
            longitude,
            region_name,
            district_name,
            ward_name
        FROM locations_search
        ORDER BY type, name
    """)

    rows = pg_cursor.fetchall()
    print(f"✓ Fetched {len(rows):,} rows from PostgreSQL")

    # Insert into SQLite
    print("Inserting data into SQLite...")
    sqlite_cursor = sqlite_conn.cursor()

    insert_sql = """
        INSERT INTO locations_search
        (name, type, admin_level, display_name, latitude, longitude,
         region_name, district_name, district_status, ward_name)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """

    batch_size = 1000
    for i in range(0, len(rows), batch_size):
        batch = rows[i:i + batch_size]
        data = []
        for row in batch:
            # Extract district status and clean district name
            clean_district, district_status = extract_district_status(row['district_name'])

            # Also update the name field if it's a district type
            clean_name = row['name']
            if row['type'] == 'district':
                clean_name, _ = extract_district_status(row['name'])

            data.append((
                clean_name,
                row['type'],
                row['admin_level'],
                row['display_name'],
                row['latitude'],
                row['longitude'],
                row['region_name'],
                clean_district,
                district_status,
                row['ward_name']
            ))

        sqlite_cursor.executemany(insert_sql, data)
        sqlite_conn.commit()
        print(f"  Progress: {min(i + batch_size, len(rows)):,}/{len(rows):,} rows")

    # Add metadata
    import datetime
    sqlite_cursor.execute(
        "INSERT INTO metadata (key, value) VALUES (?, ?)",
        ("exported_at", datetime.datetime.now().isoformat())
    )
    sqlite_cursor.execute(
        "INSERT INTO metadata (key, value) VALUES (?, ?)",
        ("version", "1.3")
    )
    sqlite_cursor.execute(
        "INSERT INTO metadata (key, value) VALUES (?, ?)",
        ("total_records", str(len(rows)))
    )
    sqlite_conn.commit()

    # Get database size
    db_size = SQLITE_OUTPUT.stat().st_size
    db_size_mb = db_size / (1024 * 1024)

    # Count by type
    sqlite_cursor.execute("SELECT type, COUNT(*) as count FROM locations_search GROUP BY type")
    type_counts = {row[0]: row[1] for row in sqlite_cursor.fetchall()}

    # Close connections
    pg_cursor.close()
    pg_conn.close()
    sqlite_cursor.close()
    sqlite_conn.close()

    # Print summary
    print("\n" + "="*60)
    print("✓ Export completed successfully!")
    print("="*60)
    print(f"Database file: {SQLITE_OUTPUT}")
    print(f"Database size: {db_size_mb:.2f} MB")
    print(f"Total records: {len(rows):,}")
    print("\nBreakdown by type:")
    for loc_type, count in sorted(type_counts.items()):
        print(f"  {loc_type:12s}: {count:,}")
    print("="*60)


if __name__ == "__main__":
    try:
        export_data()
    except Exception as e:
        print(f"✗ Error: {e}", file=sys.stderr)
        sys.exit(1)
