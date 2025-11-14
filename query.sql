\pset pager off

-- Inspect denormalized locations table
SELECT 'locations_total' AS metric, COUNT(*) AS value FROM locations_search;

SELECT type, COUNT(*) AS count
FROM locations_search
GROUP BY type
ORDER BY count DESC;

-- Inspect raw OSM line data for named streets
SELECT 'planet_osm_line_total' AS metric, COUNT(*) AS value FROM planet_osm_line;

SELECT 'named_highways' AS metric, COUNT(*) AS value
FROM planet_osm_line
WHERE highway IS NOT NULL AND name IS NOT NULL;

SELECT highway, COUNT(*) AS count
FROM planet_osm_line
WHERE highway IS NOT NULL AND name IS NOT NULL
GROUP BY highway
ORDER BY count DESC
LIMIT 20;

-- Examine reference-only highways
SELECT 'ref_only_highways' AS metric, COUNT(*) AS value
FROM planet_osm_line
WHERE highway IS NOT NULL
  AND name IS NULL
  AND ref IS NOT NULL;

SELECT 'name_sw' AS metric, COUNT(*) AS value
FROM planet_osm_line
WHERE tags ? 'name:sw';

SELECT 'name_en' AS metric, COUNT(*) AS value
FROM planet_osm_line
WHERE tags ? 'name:en';

SELECT 'official_name' AS metric, COUNT(*) AS value
FROM planet_osm_line
WHERE tags ? 'official_name';
