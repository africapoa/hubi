-- Fix location display format and remove duplicates
-- Change "Kimara Mwisho : Bus Stop : Ward : District : Region"
-- to "Kimara Mwisho Bus Stop, Ward, District, Region"

-- Step 1: Remove exact duplicates
DELETE FROM locations_search a
USING locations_search b
WHERE a.id > b.id
  AND a.name = b.name
  AND a.type = b.type
  AND COALESCE(a.ward_name, '') = COALESCE(b.ward_name, '')
  AND COALESCE(a.district_name, '') = COALESCE(b.district_name, '')
  AND COALESCE(a.region_name, '') = COALESCE(b.region_name, '');

SELECT 'After removing duplicates:' as status;
SELECT type, COUNT(*) as count
FROM locations_search
GROUP BY type
ORDER BY count DESC;

-- Step 2: Update display_name format
-- For bus stops and fuel stations, include type in name part (not with colon)
-- Format: "Name Type, Ward, District, Region" instead of "Name : Type : Ward : District : Region"

UPDATE locations_search
SET display_name =
  name ||
  CASE
    WHEN type = 'bus_stop' THEN ' Bus Stop'
    WHEN type = 'fuel' THEN ' Petrol Station'
    ELSE ''
  END ||
  COALESCE(', ' || ward_name, '') ||
  COALESCE(', ' || district_name, '') ||
  COALESCE(', ' || region_name, '')
WHERE type IN ('street', 'bus_stop', 'fuel')
  AND (region_name IS NOT NULL OR district_name IS NOT NULL OR ward_name IS NOT NULL);

-- Show examples
SELECT 'Example: Updated Kimara locations' as status;
SELECT name, type, display_name
FROM locations_search
WHERE name LIKE 'Kimara%'
ORDER BY name
LIMIT 10;
