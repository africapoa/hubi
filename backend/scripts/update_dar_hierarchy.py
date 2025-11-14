#!/usr/bin/env python3
"""
Update hierarchy (region, district, ward) for locations in Dar es Salaam only.
This is faster than repopulating the entire database.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))

import psycopg2
from psycopg2.extras import RealDictCursor

PG_CONFIG = {
    "host": "172.17.0.1",
    "port": 5432,
    "database": "hubi",
    "user": "hubi",
    "password": "hubi_dev"
}


def get_admin_hierarchy(conn, lat, lng):
    """Get administrative hierarchy using nearest boundary approach."""
    cursor = conn.cursor(cursor_factory=RealDictCursor)

    # First try: ST_Contains (exact containment)
    cursor.execute("""
        SELECT name, admin_level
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

    hierarchy = {'region': None, 'district': None, 'ward': None}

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


def update_dar_hierarchy():
    """Update hierarchy for locations in Dar es Salaam."""
    conn = psycopg2.connect(**PG_CONFIG)
    cursor = conn.cursor(cursor_factory=RealDictCursor)

    print("Fetching locations that need hierarchy updates...")

    # Get all locations within 50km of Dar es Salaam center (rough filter)
    # Dar es Salaam is roughly at -6.8, 39.3
    cursor.execute("""
        SELECT id, name, type, latitude, longitude
        FROM locations_search
        WHERE
            latitude BETWEEN -7.2 AND -6.4
            AND longitude BETWEEN 38.9 AND 39.7
            AND (region_name IS NULL OR district_name IS NULL OR ward_name IS NULL)
        ORDER BY type, name
    """)

    locations = cursor.fetchall()
    print(f"Found {len(locations):,} locations to update in Dar es Salaam area")

    if len(locations) == 0:
        print("No locations need updating!")
        cursor.close()
        conn.close()
        return

    updated = 0
    for i, loc in enumerate(locations):
        if i % 100 == 0:
            print(f"Progress: {i:,}/{len(locations):,} ({updated:,} updated)")

        hierarchy = get_admin_hierarchy(conn, loc['latitude'], loc['longitude'])

        # Only update if we got Dar es-Salaam as the region
        if hierarchy['region'] == 'Dar es-Salaam':
            clean_district = clean_district_name(hierarchy['district'])

            # Build display name based on type
            parts = [loc['name']]

            if loc['type'] == 'bus_stop':
                parts.append('Bus Stop')
            elif loc['type'] == 'fuel':
                parts.append('Petrol Station')

            if hierarchy['ward']:
                parts.append(hierarchy['ward'])
            if clean_district:
                parts.append(clean_district)
            if hierarchy['region']:
                parts.append(hierarchy['region'])

            display_name = ' : '.join(parts)

            cursor.execute("""
                UPDATE locations_search
                SET
                    region_name = %s,
                    district_name = %s,
                    ward_name = %s,
                    display_name = %s
                WHERE id = %s
            """, (
                hierarchy['region'],
                clean_district,
                hierarchy['ward'],
                display_name,
                loc['id']
            ))
            updated += 1

        # Commit every 100 records
        if (i + 1) % 100 == 0:
            conn.commit()

    conn.commit()
    print(f"\n✓ Updated {updated:,} locations in Dar es Salaam")

    cursor.close()
    conn.close()


if __name__ == "__main__":
    try:
        update_dar_hierarchy()
    except Exception as e:
        print(f"✗ Error: {e}", file=sys.stderr)
        import traceback
        traceback.print_exc()
        sys.exit(1)
