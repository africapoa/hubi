-- Optimized population for Dar es Salaam using distance-based assignment
-- This is fast because we only check against 5 Dar districts, not 390 Tanzania districts!

-- Step 1: Clear and add admin boundaries (30 seconds)
TRUNCATE TABLE locations_search RESTART IDENTITY CASCADE;

INSERT INTO locations_search
(name, type, display_name, latitude, longitude, geom, admin_level)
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
    admin_level
FROM planet_osm_polygon
WHERE
    boundary = 'administrative'
    AND admin_level IN ('4', '5', '9')
    AND name IS NOT NULL;

SELECT 'Step 1: Added ' || COUNT(*) || ' administrative boundaries' FROM locations_search;

-- Step 2: Add streets in Dar (no hierarchy yet) - 30 seconds
INSERT INTO locations_search
(name, type, display_name, latitude, longitude, geom)
SELECT DISTINCT
    l.name,
    'street' as type,
    l.name as display_name,
    ST_Y(ST_Transform(ST_Centroid(l.way), 4326)) as latitude,
    ST_X(ST_Transform(ST_Centroid(l.way), 4326)) as longitude,
    ST_Centroid(l.way)::geography as geom
FROM planet_osm_line l
WHERE
    l.name IS NOT NULL
    AND l.highway IS NOT NULL
    AND l.highway NOT IN ('motorway', 'trunk', 'primary', 'secondary', 'track', 'path', 'footway', 'cycleway', 'steps')
    AND ST_DWithin(
        ST_Centroid(l.way)::geography,
        ST_SetSRID(ST_MakePoint(39.2, -6.8), 4326)::geography,
        50000
    );

SELECT 'Step 2: Added ' || COUNT(*) || ' streets' FROM locations_search WHERE type='street';

-- Step 3: Add bus stops in Dar - 10 seconds
INSERT INTO locations_search
(name, type, display_name, latitude, longitude, geom)
SELECT DISTINCT
    p.name,
    'bus_stop' as type,
    p.name || ' : Bus Stop' as display_name,
    ST_Y(ST_Transform(p.way, 4326)) as latitude,
    ST_X(ST_Transform(p.way, 4326)) as longitude,
    p.way::geography as geom
FROM planet_osm_point p
WHERE
    p.name IS NOT NULL
    AND p.highway = 'bus_stop'
    AND ST_DWithin(
        p.way::geography,
        ST_SetSRID(ST_MakePoint(39.2, -6.8), 4326)::geography,
        50000
    )
UNION
SELECT DISTINCT
    p.name,
    'bus_stop' as type,
    p.name || ' : Bus Stop' as display_name,
    ST_Y(ST_Transform(ST_Centroid(p.way), 4326)) as latitude,
    ST_X(ST_Transform(ST_Centroid(p.way), 4326)) as longitude,
    ST_Centroid(p.way)::geography as geom
FROM planet_osm_polygon p
WHERE
    p.name IS NOT NULL
    AND p.highway = 'bus_stop'
    AND ST_DWithin(
        ST_Centroid(p.way)::geography,
        ST_SetSRID(ST_MakePoint(39.2, -6.8), 4326)::geography,
        50000
    );

SELECT 'Step 3: Added ' || COUNT(*) || ' bus stops' FROM locations_search WHERE type='bus_stop';

-- Step 4: Add petrol stations - 5 seconds
INSERT INTO locations_search
(name, type, display_name, latitude, longitude, geom)
SELECT DISTINCT
    p.name,
    'fuel' as type,
    p.name || ' : Petrol Station' as display_name,
    ST_Y(ST_Transform(p.way, 4326)) as latitude,
    ST_X(ST_Transform(p.way, 4326)) as longitude,
    p.way::geography as geom
FROM planet_osm_point p
WHERE
    p.name IS NOT NULL
    AND p.amenity = 'fuel'
    AND ST_DWithin(
        p.way::geography,
        ST_SetSRID(ST_MakePoint(39.2, -6.8), 4326)::geography,
        50000
    )
UNION
SELECT DISTINCT
    p.name,
    'fuel' as type,
    p.name || ' : Petrol Station' as display_name,
    ST_Y(ST_Transform(ST_Centroid(p.way), 4326)) as latitude,
    ST_X(ST_Transform(ST_Centroid(p.way), 4326)) as longitude,
    ST_Centroid(p.way)::geography as geom
FROM planet_osm_polygon p
WHERE
    p.name IS NOT NULL
    AND p.amenity = 'fuel'
    AND ST_DWithin(
        ST_Centroid(p.way)::geography,
        ST_SetSRID(ST_MakePoint(39.2, -6.8), 4326)::geography,
        50000
    );

SELECT 'Step 4: Added ' || COUNT(*) || ' petrol stations' FROM locations_search WHERE type='fuel';

-- Step 5: Assign hierarchy for Dar locations using distance (2-3 minutes)
-- This is fast because we only check 5 Dar districts, not 390!
SELECT 'Step 5: Assigning hierarchy to Dar es Salaam locations...';

UPDATE locations_search l
SET
  region_name = 'Dar es-Salaam',
  district_name = (
    SELECT REGEXP_REPLACE(p.name, ' (Municipal|Town Council|City Council)$', '')
    FROM planet_osm_polygon p
    WHERE p.boundary='administrative'
      AND p.admin_level='5'
      AND p.name IN ('Ubungo Municipal', 'Kinondoni Municipal',
                     'Ilala Municipal', 'Temeke MC', 'Kigamboni Municipal')
    ORDER BY ST_Distance(p.way::geography, l.geom)
    LIMIT 1
  ),
  ward_name = (
    SELECT p.name
    FROM planet_osm_polygon p
    WHERE p.boundary='administrative'
      AND p.admin_level='9'
      AND ST_DWithin(p.way::geography, l.geom, 10000)  -- within 10km
    ORDER BY ST_Distance(p.way::geography, l.geom)
    LIMIT 1
  )
WHERE l.type IN ('street', 'bus_stop', 'fuel')
  AND l.latitude BETWEEN -7.2 AND -6.4
  AND l.longitude BETWEEN 38.9 AND 39.7;

-- Step 6: Update display names with hierarchy
UPDATE locations_search l
SET display_name =
  l.name ||
  CASE
    WHEN l.type = 'bus_stop' THEN ' : Bus Stop'
    WHEN l.type = 'fuel' THEN ' : Petrol Station'
    ELSE ''
  END ||
  COALESCE(' : ' || l.ward_name, '') ||
  COALESCE(' : ' || l.district_name, '') ||
  COALESCE(' : ' || l.region_name, '')
WHERE l.type IN ('street', 'bus_stop', 'fuel')
  AND (l.region_name IS NOT NULL OR l.district_name IS NOT NULL OR l.ward_name IS NOT NULL);

-- Final summary
SELECT '=== FINAL SUMMARY ===' as status;
SELECT type, COUNT(*) as count
FROM locations_search
GROUP BY type
ORDER BY count DESC;

SELECT COUNT(*) as total_locations FROM locations_search;

-- Show some examples
SELECT 'Example: Kimara locations with hierarchy:' as status;
SELECT name, type, display_name
FROM locations_search
WHERE name LIKE 'Kimara%'
ORDER BY name
LIMIT 5;
