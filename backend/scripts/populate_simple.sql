-- Simple and fast population - import locations without hierarchy
-- Hierarchy will show as NULL which the app will handle gracefully

-- Clear existing data
TRUNCATE TABLE locations_search RESTART IDENTITY CASCADE;

-- 1. Add administrative boundaries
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

-- 2. Add streets (Dar es Salaam area - 50km radius)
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

-- 3. Add bus stops (Dar es Salaam area)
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

-- 4. Add petrol stations (Dar es Salaam area)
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

-- Display summary
SELECT type, COUNT(*) as count
FROM locations_search
GROUP BY type
ORDER BY count DESC;

SELECT COUNT(*) as total FROM locations_search;
