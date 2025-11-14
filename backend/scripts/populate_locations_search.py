#!/usr/bin/env python3
"""
Populate locations_search table with streets, bus stops, petrol stations, and other landmarks.
This creates a denormalized table for fast autocomplete queries.
"""
import sys
from pathlib import Path

# Add parent directory to path to import app modules
sys.path.insert(0, str(Path(__file__).parent.parent))

import psycopg2
from psycopg2.extras import RealDictCursor

# Database configuration (using Docker host IP)
PG_CONFIG = {
    "host": "172.17.0.1",
    "port": 5432,
    "database": "hubi",
    "user": "hubi",
    "password": "hubi_dev"
}


def get_admin_hierarchy(conn, lat, lng):
    """Get administrative hierarchy (region, district, ward) for a point.

    First tries ST_Contains to find boundaries that contain the point.
    If none found, falls back to finding the nearest boundary (within 50km).
    """
    cursor = conn.cursor(cursor_factory=RealDictCursor)

    # First try: ST_Contains (exact containment)
    cursor.execute("""
        SELECT
            name,
            admin_level
        FROM planet_osm_polygon
        WHERE
            boundary = 'administrative'
            AND admin_level IN ('4', '5', '9')
            AND ST_Contains(
                way,
                ST_Transform(ST_SetSRID(ST_MakePoint(%s, %s), 4326), 3857)
            )
        ORDER BY admin_level::int DESC
    """, (lng, lat))

    hierarchy = {
        'region': None,
        'district': None,
        'ward': None
    }

    rows = cursor.fetchall()
    for row in rows:
        level = row['admin_level']
        if level == '4':
            hierarchy['region'] = row['name']
        elif level == '5':
            hierarchy['district'] = row['name']
        elif level == '9':
            hierarchy['ward'] = row['name']

    # If any level is missing, try finding nearest boundary (within 50km)
    if not hierarchy['region'] or not hierarchy['district'] or not hierarchy['ward']:
        # Find nearest boundaries for missing levels
        for level, level_name in [('4', 'region'), ('5', 'district'), ('9', 'ward')]:
            if not hierarchy[level_name]:
                cursor.execute("""
                    SELECT name
                    FROM planet_osm_polygon
                    WHERE
                        boundary = 'administrative'
                        AND admin_level = %s
                        AND ST_DWithin(
                            way::geography,
                            ST_SetSRID(ST_MakePoint(%s, %s), 4326)::geography,
                            50000
                        )
                    ORDER BY ST_Distance(
                        way::geography,
                        ST_SetSRID(ST_MakePoint(%s, %s), 4326)::geography
                    )
                    LIMIT 1
                """, (level, lng, lat, lng, lat))

                nearest = cursor.fetchone()
                if nearest:
                    hierarchy[level_name] = nearest['name']

    cursor.close()
    return hierarchy


def clean_district_name(district_name):
    """Remove Municipal/Town Council/City Council suffixes."""
    if not district_name:
        return district_name

    suffixes = [' Municipal', ' Town Council', ' City Council']
    for suffix in suffixes:
        if district_name.endswith(suffix):
            return district_name[:-len(suffix)].strip()

    return district_name


def populate_locations():
    """Populate locations_search table with various location types."""

    conn = psycopg2.connect(**PG_CONFIG)
    cursor = conn.cursor(cursor_factory=RealDictCursor)

    print("Clearing existing locations_search table...")
    cursor.execute("TRUNCATE TABLE locations_search RESTART IDENTITY CASCADE")
    conn.commit()

    # 1. Add administrative boundaries (regions, districts, wards)
    print("\n1. Adding administrative boundaries...")
    cursor.execute("""
        INSERT INTO locations_search
        (name, type, display_name, latitude, longitude, geom, admin_level, region_name, district_name, ward_name)
        SELECT
            name,
            CASE
                WHEN admin_level = '4' THEN 'region'
                WHEN admin_level = '5' THEN 'district'
                WHEN admin_level = '9' THEN 'ward'
            END as type,
            name as display_name,
            ST_Y(ST_Transform(ST_Centroid(way), 4326)) as latitude,
            ST_X(ST_Transform(ST_Centroid(way), 4326)) as longitude,
            ST_Centroid(way)::geography as geom,
            admin_level,
            NULL as region_name,
            NULL as district_name,
            NULL as ward_name
        FROM planet_osm_polygon
        WHERE
            boundary = 'administrative'
            AND admin_level IN ('4', '5', '9')
            AND name IS NOT NULL
    """)
    admin_count = cursor.rowcount
    conn.commit()
    print(f"   Added {admin_count:,} administrative boundaries")

    # 2. Add streets (from lines - roads)
    print("\n2. Adding streets from road network...")
    cursor.execute("""
        SELECT
            name,
            highway,
            ST_Y(ST_Transform(ST_Centroid(way), 4326)) as latitude,
            ST_X(ST_Transform(ST_Centroid(way), 4326)) as longitude
        FROM planet_osm_line
        WHERE
            name IS NOT NULL
            AND highway IS NOT NULL
            AND highway NOT IN ('motorway', 'trunk', 'primary', 'secondary', 'track', 'path', 'footway', 'cycleway', 'steps')
        ORDER BY name
    """)

    streets = cursor.fetchall()
    print(f"   Found {len(streets):,} streets, computing hierarchies...")

    street_count = 0
    for i, street in enumerate(streets):
        if i % 500 == 0:
            print(f"   Progress: {i:,}/{len(streets):,}")

        hierarchy = get_admin_hierarchy(conn, street['latitude'], street['longitude'])
        clean_district = clean_district_name(hierarchy['district'])

        # Build display name with hierarchy
        parts = [street['name']]
        if hierarchy['ward']:
            parts.append(hierarchy['ward'])
        if clean_district:
            parts.append(clean_district)
        if hierarchy['region']:
            parts.append(hierarchy['region'])
        display_name = ' : '.join(parts)

        cursor.execute("""
            INSERT INTO locations_search
            (name, type, display_name, latitude, longitude, geom, region_name, district_name, ward_name)
            VALUES (%s, %s, %s, %s, %s, ST_SetSRID(ST_MakePoint(%s, %s), 4326)::geography, %s, %s, %s)
        """, (
            street['name'],
            'street',
            display_name,
            street['latitude'],
            street['longitude'],
            street['longitude'],
            street['latitude'],
            hierarchy['region'],
            clean_district,
            hierarchy['ward']
        ))
        street_count += 1

    conn.commit()
    print(f"   Added {street_count:,} streets")

    # 3. Add bus stops
    print("\n3. Adding bus stops...")
    cursor.execute("""
        SELECT
            name,
            ST_Y(ST_Transform(way, 4326)) as latitude,
            ST_X(ST_Transform(way, 4326)) as longitude
        FROM planet_osm_point
        WHERE
            name IS NOT NULL
            AND highway = 'bus_stop'

        UNION

        SELECT
            name,
            ST_Y(ST_Transform(ST_Centroid(way), 4326)) as latitude,
            ST_X(ST_Transform(ST_Centroid(way), 4326)) as longitude
        FROM planet_osm_polygon
        WHERE
            name IS NOT NULL
            AND highway = 'bus_stop'
    """)

    bus_stops = cursor.fetchall()
    print(f"   Found {len(bus_stops):,} bus stops, computing hierarchies...")

    bus_stop_count = 0
    for i, stop in enumerate(bus_stops):
        if i % 100 == 0:
            print(f"   Progress: {i:,}/{len(bus_stops):,}")

        hierarchy = get_admin_hierarchy(conn, stop['latitude'], stop['longitude'])
        clean_district = clean_district_name(hierarchy['district'])

        parts = [stop['name'], 'Bus Stop']
        if hierarchy['ward']:
            parts.append(hierarchy['ward'])
        if clean_district:
            parts.append(clean_district)
        display_name = ' : '.join(parts)

        cursor.execute("""
            INSERT INTO locations_search
            (name, type, display_name, latitude, longitude, geom, region_name, district_name, ward_name)
            VALUES (%s, %s, %s, %s, %s, ST_SetSRID(ST_MakePoint(%s, %s), 4326)::geography, %s, %s, %s)
        """, (
            stop['name'],
            'bus_stop',
            display_name,
            stop['latitude'],
            stop['longitude'],
            stop['longitude'],
            stop['latitude'],
            hierarchy['region'],
            clean_district,
            hierarchy['ward']
        ))
        bus_stop_count += 1

    conn.commit()
    print(f"   Added {bus_stop_count:,} bus stops")

    # 4. Add petrol stations (fuel)
    print("\n4. Adding petrol stations...")
    cursor.execute("""
        SELECT
            name,
            ST_Y(ST_Transform(way, 4326)) as latitude,
            ST_X(ST_Transform(way, 4326)) as longitude
        FROM planet_osm_point
        WHERE
            name IS NOT NULL
            AND amenity = 'fuel'

        UNION

        SELECT
            name,
            ST_Y(ST_Transform(ST_Centroid(way), 4326)) as latitude,
            ST_X(ST_Transform(ST_Centroid(way), 4326)) as longitude
        FROM planet_osm_polygon
        WHERE
            name IS NOT NULL
            AND amenity = 'fuel'
    """)

    fuel_stations = cursor.fetchall()
    print(f"   Found {len(fuel_stations):,} petrol stations, computing hierarchies...")

    fuel_count = 0
    for i, station in enumerate(fuel_stations):
        hierarchy = get_admin_hierarchy(conn, station['latitude'], station['longitude'])
        clean_district = clean_district_name(hierarchy['district'])

        parts = [station['name'], 'Petrol Station']
        if clean_district:
            parts.append(clean_district)
        display_name = ' : '.join(parts)

        cursor.execute("""
            INSERT INTO locations_search
            (name, type, display_name, latitude, longitude, geom, region_name, district_name, ward_name)
            VALUES (%s, %s, %s, %s, %s, ST_SetSRID(ST_MakePoint(%s, %s), 4326)::geography, %s, %s, %s)
        """, (
            station['name'],
            'fuel',
            display_name,
            station['latitude'],
            station['longitude'],
            station['longitude'],
            station['latitude'],
            hierarchy['region'],
            clean_district,
            hierarchy['ward']
        ))
        fuel_count += 1

    conn.commit()
    print(f"   Added {fuel_count:,} petrol stations")

    # 5. Add other useful landmarks (schools, hospitals, churches, mosques)
    print("\n5. Adding other landmarks (schools, hospitals, places of worship)...")
    cursor.execute("""
        SELECT
            name,
            CASE
                WHEN amenity IN ('school', 'college', 'university') THEN 'school'
                WHEN amenity IN ('hospital', 'clinic', 'pharmacy') THEN 'hospital'
                WHEN amenity IN ('place_of_worship') THEN 'place_of_worship'
                WHEN amenity IN ('bank') THEN 'bank'
                WHEN amenity IN ('market', 'marketplace') THEN 'market'
                ELSE 'landmark'
            END as landmark_type,
            ST_Y(ST_Transform(way, 4326)) as latitude,
            ST_X(ST_Transform(way, 4326)) as longitude
        FROM planet_osm_point
        WHERE
            name IS NOT NULL
            AND amenity IN ('school', 'college', 'university', 'hospital', 'clinic', 'pharmacy', 'place_of_worship', 'bank', 'market', 'marketplace')

        UNION

        SELECT
            name,
            CASE
                WHEN amenity IN ('school', 'college', 'university') THEN 'school'
                WHEN amenity IN ('hospital', 'clinic', 'pharmacy') THEN 'hospital'
                WHEN amenity IN ('place_of_worship') THEN 'place_of_worship'
                WHEN amenity IN ('bank') THEN 'bank'
                WHEN amenity IN ('market', 'marketplace') THEN 'market'
                ELSE 'landmark'
            END as landmark_type,
            ST_Y(ST_Transform(ST_Centroid(way), 4326)) as latitude,
            ST_X(ST_Transform(ST_Centroid(way), 4326)) as longitude
        FROM planet_osm_polygon
        WHERE
            name IS NOT NULL
            AND amenity IN ('school', 'college', 'university', 'hospital', 'clinic', 'pharmacy', 'place_of_worship', 'bank', 'market', 'marketplace')
    """)

    landmarks = cursor.fetchall()
    print(f"   Found {len(landmarks):,} landmarks, computing hierarchies...")

    landmark_count = 0
    for i, landmark in enumerate(landmarks):
        if i % 100 == 0:
            print(f"   Progress: {i:,}/{len(landmarks):,}")

        hierarchy = get_admin_hierarchy(conn, landmark['latitude'], landmark['longitude'])
        clean_district = clean_district_name(hierarchy['district'])

        parts = [landmark['name']]
        if clean_district:
            parts.append(clean_district)
        display_name = ' : '.join(parts)

        cursor.execute("""
            INSERT INTO locations_search
            (name, type, display_name, latitude, longitude, geom, region_name, district_name, ward_name)
            VALUES (%s, %s, %s, %s, %s, ST_SetSRID(ST_MakePoint(%s, %s), 4326)::geography, %s, %s, %s)
        """, (
            landmark['name'],
            landmark['landmark_type'],
            display_name,
            landmark['latitude'],
            landmark['longitude'],
            landmark['longitude'],
            landmark['latitude'],
            hierarchy['region'],
            clean_district,
            hierarchy['ward']
        ))
        landmark_count += 1

    conn.commit()
    print(f"   Added {landmark_count:,} landmarks")

    # Summary
    print("\n" + "="*60)
    print("✓ Population completed successfully!")
    print("="*60)
    cursor.execute("SELECT type, COUNT(*) as count FROM locations_search GROUP BY type ORDER BY count DESC")
    print("\nBreakdown by type:")
    for row in cursor.fetchall():
        print(f"  {row['type']:20s}: {row['count']:,}")

    cursor.execute("SELECT COUNT(*) as total FROM locations_search")
    total = cursor.fetchone()['total']
    print(f"\n  {'TOTAL':20s}: {total:,}")
    print("="*60)

    cursor.close()
    conn.close()


if __name__ == "__main__":
    try:
        populate_locations()
    except Exception as e:
        print(f"✗ Error: {e}", file=sys.stderr)
        import traceback
        traceback.print_exc()
        sys.exit(1)
