-- Rebuild the denormalized locations_search table from the OSM import
-- Requires PostGIS (already enabled in the postgres container)
BEGIN;

TRUNCATE locations_search RESTART IDENTITY;

-- Insert regions (admin level 4)
WITH regions AS (
    SELECT
        name,
        admin_level,
        ST_PointOnSurface(way) AS geom
    FROM planet_osm_polygon
    WHERE boundary = 'administrative'
      AND admin_level = '4'
      AND name IS NOT NULL
)
INSERT INTO locations_search (
    name,
    type,
    display_name,
    latitude,
    longitude,
    geom,
    ward_name,
    district_name,
    region_name,
    admin_level
)
SELECT
    r.name,
    'region',
    r.name,
    ST_Y(r.geom) AS latitude,
    ST_X(r.geom) AS longitude,
    ST_SetSRID(r.geom, 4326)::geography,
    NULL,
    NULL,
    r.name,
    r.admin_level
FROM regions r;

-- Insert districts (admin level 5)
WITH districts AS (
    SELECT
        name,
        admin_level,
        ST_PointOnSurface(way) AS geom
    FROM planet_osm_polygon
    WHERE boundary = 'administrative'
      AND admin_level = '5'
      AND name IS NOT NULL
)
INSERT INTO locations_search (
    name,
    type,
    display_name,
    latitude,
    longitude,
    geom,
    ward_name,
    district_name,
    region_name,
    admin_level
)
SELECT
    d.name,
    'district',
    concat_ws(' : ', d.name, region_parent.name) AS display_name,
    ST_Y(d.geom) AS latitude,
    ST_X(d.geom) AS longitude,
    ST_SetSRID(d.geom, 4326)::geography,
    NULL,
    d.name,
    region_parent.name,
    d.admin_level
FROM districts d
LEFT JOIN LATERAL (
    SELECT name
    FROM planet_osm_polygon p
    WHERE p.boundary = 'administrative'
      AND p.admin_level = '4'
      AND ST_Contains(p.way, d.geom)
    ORDER BY ST_Area(p.way) DESC
    LIMIT 1
) AS region_parent ON TRUE;

-- Insert wards (admin level 9)
WITH wards AS (
    SELECT
        name,
        admin_level,
        ST_PointOnSurface(way) AS geom
    FROM planet_osm_polygon
    WHERE boundary = 'administrative'
      AND admin_level = '9'
      AND name IS NOT NULL
)
INSERT INTO locations_search (
    name,
    type,
    display_name,
    latitude,
    longitude,
    geom,
    ward_name,
    district_name,
    region_name,
    admin_level
)
SELECT
    w.name,
    'ward',
    concat_ws(' : ', w.name, district_parent.name, region_parent.name),
    ST_Y(w.geom) AS latitude,
    ST_X(w.geom) AS longitude,
    ST_SetSRID(w.geom, 4326)::geography,
    w.name,
    district_parent.name,
    region_parent.name,
    w.admin_level
FROM wards w
LEFT JOIN LATERAL (
    SELECT name, way
    FROM planet_osm_polygon p
    WHERE p.boundary = 'administrative'
      AND p.admin_level = '5'
      AND ST_Contains(p.way, w.geom)
    ORDER BY ST_Area(p.way) DESC
    LIMIT 1
) AS district_parent ON TRUE
LEFT JOIN LATERAL (
    SELECT name
    FROM planet_osm_polygon p
    WHERE p.boundary = 'administrative'
      AND p.admin_level = '4'
      AND ST_Contains(p.way, COALESCE(district_parent.way, w.geom))
    ORDER BY ST_Area(p.way) DESC
    LIMIT 1
) AS region_parent ON TRUE;

-- Insert streets with richer fallback logic for names (covers missing streets)
WITH candidate_streets AS (
    SELECT
        osm_id,
        COALESCE(
            NULLIF(name, ''),
            NULLIF(tags -> 'official_name', ''),
            NULLIF(tags -> 'name:sw', ''),
            NULLIF(tags -> 'name:en', ''),
            NULLIF(tags -> 'alt_name', ''),
            NULLIF(ref, '')
        ) AS street_name,
        ST_LineInterpolatePoint(way, 0.5) AS geom
    FROM planet_osm_line
    WHERE highway IS NOT NULL
),
named_streets AS (
    SELECT *
    FROM candidate_streets
    WHERE street_name IS NOT NULL
),
enriched AS (
    SELECT
        s.street_name,
        s.geom,
        ward_parent.name AS ward_name,
        district_parent.name AS district_name,
        region_parent.name AS region_name,
        ROW_NUMBER() OVER (
            PARTITION BY s.street_name,
                         COALESCE(ward_parent.name, ''),
                         COALESCE(district_parent.name, ''),
                         COALESCE(region_parent.name, '')
            ORDER BY s.osm_id
        ) AS rn
    FROM named_streets s
    LEFT JOIN LATERAL (
        SELECT name
        FROM planet_osm_polygon p
        WHERE p.boundary = 'administrative'
          AND p.admin_level = '9'
          AND ST_Contains(p.way, s.geom)
        ORDER BY ST_Area(p.way) DESC
        LIMIT 1
    ) AS ward_parent ON TRUE
    LEFT JOIN LATERAL (
        SELECT name
        FROM planet_osm_polygon p
        WHERE p.boundary = 'administrative'
          AND p.admin_level = '5'
          AND ST_Contains(p.way, s.geom)
        ORDER BY ST_Area(p.way) DESC
        LIMIT 1
    ) AS district_parent ON TRUE
    LEFT JOIN LATERAL (
        SELECT name
        FROM planet_osm_polygon p
        WHERE p.boundary = 'administrative'
          AND p.admin_level = '4'
          AND ST_Contains(p.way, s.geom)
        ORDER BY ST_Area(p.way) DESC
        LIMIT 1
    ) AS region_parent ON TRUE
)
INSERT INTO locations_search (
    name,
    type,
    display_name,
    latitude,
    longitude,
    geom,
    ward_name,
    district_name,
    region_name,
    admin_level
)
SELECT
    e.street_name,
    'street',
    concat_ws(' : ', e.street_name, e.ward_name, e.district_name, e.region_name),
    ST_Y(e.geom) AS latitude,
    ST_X(e.geom) AS longitude,
    ST_SetSRID(e.geom, 4326)::geography,
    e.ward_name,
    e.district_name,
    e.region_name,
    NULL
FROM enriched e
WHERE e.rn = 1;

ANALYZE locations_search;

COMMIT;
