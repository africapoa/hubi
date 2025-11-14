-- Fast population of locations_search using SQL queries instead of Python loops
-- This is MUCH faster than individual nearest-neighbor queries

-- 1. Clear existing data
TRUNCATE TABLE locations_search RESTART IDENTITY CASCADE;

-- 2. Add administrative boundaries (regions, districts, wards)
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
    AND name IS NOT NULL;

-- 3. Add streets (simplified - only for Dar es Salaam region to start)
-- First, get streets near Dar es Salaam
WITH dar_streets AS (
    SELECT
        l.name,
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
            50000  -- 50km from Dar center
        )
),
-- Find nearest district for each street
street_districts AS (
    SELECT DISTINCT ON (s.name, s.latitude, s.longitude)
        s.name,
        s.latitude,
        s.longitude,
        s.geom,
        d.name as district_name,
        r.name as region_name,
        w.name as ward_name
    FROM dar_streets s
    CROSS JOIN LATERAL (
        SELECT name
        FROM planet_osm_polygon
        WHERE boundary = 'administrative' AND admin_level = '5'
        ORDER BY ST_Distance(way::geography, s.geom)
        LIMIT 1
    ) d
    CROSS JOIN LATERAL (
        SELECT name
        FROM planet_osm_polygon
        WHERE boundary = 'administrative' AND admin_level = '4'
        ORDER BY ST_Distance(way::geography, s.geom)
        LIMIT 1
    ) r
    LEFT JOIN LATERAL (
        SELECT name
        FROM planet_osm_polygon
        WHERE boundary = 'administrative' AND admin_level = '9'
        ORDER BY ST_Distance(way::geography, s.geom)
        LIMIT 1
    ) w ON true
)
INSERT INTO locations_search
(name, type, display_name, latitude, longitude, geom, region_name, district_name, ward_name)
SELECT
    name,
    'street' as type,
    name || COALESCE(' : ' || ward_name, '') || COALESCE(' : ' ||
        REGEXP_REPLACE(district_name, ' (Municipal|Town Council|City Council)$', ''), '') ||
        COALESCE(' : ' || region_name, '') as display_name,
    latitude,
    longitude,
    geom,
    region_name,
    REGEXP_REPLACE(district_name, ' (Municipal|Town Council|City Council)$', '') as district_name,
    ward_name
FROM street_districts;

-- 4. Add bus stops (Dar es Salaam only)
WITH dar_bus_stops AS (
    SELECT
        p.name,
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
    SELECT
        p.name,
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
        )
),
bus_stop_hierarchy AS (
    SELECT DISTINCT ON (b.name, b.latitude, b.longitude)
        b.name,
        b.latitude,
        b.longitude,
        b.geom,
        d.name as district_name,
        r.name as region_name,
        w.name as ward_name
    FROM dar_bus_stops b
    CROSS JOIN LATERAL (
        SELECT name
        FROM planet_osm_polygon
        WHERE boundary = 'administrative' AND admin_level = '5'
        ORDER BY ST_Distance(way::geography, b.geom)
        LIMIT 1
    ) d
    CROSS JOIN LATERAL (
        SELECT name
        FROM planet_osm_polygon
        WHERE boundary = 'administrative' AND admin_level = '4'
        ORDER BY ST_Distance(way::geography, b.geom)
        LIMIT 1
    ) r
    LEFT JOIN LATERAL (
        SELECT name
        FROM planet_osm_polygon
        WHERE boundary = 'administrative' AND admin_level = '9'
        ORDER BY ST_Distance(way::geography, b.geom)
        LIMIT 1
    ) w ON true
)
INSERT INTO locations_search
(name, type, display_name, latitude, longitude, geom, region_name, district_name, ward_name)
SELECT
    name,
    'bus_stop' as type,
    name || ' : Bus Stop' || COALESCE(' : ' || ward_name, '') || COALESCE(' : ' ||
        REGEXP_REPLACE(district_name, ' (Municipal|Town Council|City Council)$', ''), '') ||
        COALESCE(' : ' || region_name, '') as display_name,
    latitude,
    longitude,
    geom,
    region_name,
    REGEXP_REPLACE(district_name, ' (Municipal|Town Council|City Council)$', '') as district_name,
    ward_name
FROM bus_stop_hierarchy;

-- 5. Add petrol stations (Dar es Salaam only)
WITH dar_fuel AS (
    SELECT
        p.name,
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
    SELECT
        p.name,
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
        )
),
fuel_hierarchy AS (
    SELECT DISTINCT ON (f.name, f.latitude, f.longitude)
        f.name,
        f.latitude,
        f.longitude,
        f.geom,
        d.name as district_name,
        r.name as region_name
    FROM dar_fuel f
    CROSS JOIN LATERAL (
        SELECT name
        FROM planet_osm_polygon
        WHERE boundary = 'administrative' AND admin_level = '5'
        ORDER BY ST_Distance(way::geography, f.geom)
        LIMIT 1
    ) d
    CROSS JOIN LATERAL (
        SELECT name
        FROM planet_osm_polygon
        WHERE boundary = 'administrative' AND admin_level = '4'
        ORDER BY ST_Distance(way::geography, f.geom)
        LIMIT 1
    ) r
)
INSERT INTO locations_search
(name, type, display_name, latitude, longitude, geom, region_name, district_name, ward_name)
SELECT
    name,
    'fuel' as type,
    name || ' : Petrol Station' || COALESCE(' : ' ||
        REGEXP_REPLACE(district_name, ' (Municipal|Town Council|City Council)$', ''), '') ||
        COALESCE(' : ' || region_name, '') as display_name,
    latitude,
    longitude,
    geom,
    region_name,
    REGEXP_REPLACE(district_name, ' (Municipal|Town Council|City Council)$', '') as district_name,
    NULL as ward_name
FROM fuel_hierarchy;

-- Display summary
SELECT type, COUNT(*) as count
FROM locations_search
GROUP BY type
ORDER BY count DESC;
