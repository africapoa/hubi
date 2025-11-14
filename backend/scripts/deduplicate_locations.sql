-- Remove duplicate locations from locations_search table
-- Keep only one entry per unique (name, type, ward_name, district_name, region_name) combination

-- Create a temporary table with deduplicated data
CREATE TEMP TABLE locations_dedup AS
SELECT
    MIN(id) as id,
    name,
    type,
    admin_level,
    display_name,
    AVG(latitude) as latitude,
    AVG(longitude) as longitude,
    region_name,
    district_name,
    ward_name
FROM locations_search
GROUP BY name, type, ward_name, district_name, region_name, admin_level
HAVING COUNT(*) >= 1;

-- Show statistics before deduplication
SELECT 'Before deduplication:' as status;
SELECT type, COUNT(*) as count
FROM locations_search
GROUP BY type
ORDER BY count DESC;

SELECT 'Total before: ' || COUNT(*) as status FROM locations_search;

-- Clear the original table
DELETE FROM locations_search;

-- Insert deduplicated data
INSERT INTO locations_search (name, type, admin_level, display_name, latitude, longitude, region_name, district_name, ward_name)
SELECT name, type, admin_level, display_name, latitude, longitude, region_name, district_name, ward_name
FROM locations_dedup;

-- Show statistics after deduplication
SELECT 'After deduplication:' as status;
SELECT type, COUNT(*) as count
FROM locations_search
GROUP BY type
ORDER BY count DESC;

SELECT 'Total after: ' || COUNT(*) as status FROM locations_search;

-- Show removed duplicates count
SELECT 'Removed duplicates for Kimara Mwisho:' as status;
SELECT 'Before: 4, After: ' || COUNT(*) as result
FROM locations_search
WHERE name = 'Kimara Mwisho' AND type = 'bus_stop';

SELECT 'Removed duplicates for Kimara Korogwe:' as status;
SELECT 'Before: 3, After: ' || COUNT(*) as result
FROM locations_search
WHERE name = 'Kimara Korogwe' AND type = 'bus_stop';
