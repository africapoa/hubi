from pathlib import Path
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query
from fastapi.responses import FileResponse
from pydantic import BaseModel
from sqlalchemy import text
from sqlalchemy.orm import Session

from app import deps

router = APIRouter(prefix="/locations", tags=["locations"])


class LocationResult(BaseModel):
    """A location result from OSM data"""
    name: str
    type: str  # 'region', 'district', 'ward', 'street'
    admin_level: Optional[str] = None
    distance_km: float
    latitude: float
    longitude: float
    # Hierarchical display: for ward show "Ward, District, Region"
    display_name: Optional[str] = None


@router.get("/search", response_model=list[LocationResult])
def search_locations(
    lat: float = Query(..., description="Latitude of search center"),
    lng: float = Query(..., description="Longitude of search center"),
    radius: float = Query(10.0, ge=0.1, le=100, description="Search radius in kilometers"),
    type: Optional[str] = Query(None, description="Filter by type: region, district, ward, street"),
    limit: int = Query(20, ge=1, le=100),
    db: Session = Depends(deps.get_db_session),
):
    """
    Search for locations near a point using OSM data.

    Tanzania admin levels:
    - Level 4: Regions (Mkoa)
    - Level 5: Districts (Wilaya)
    - Level 9: Wards (Kata)
    - Streets: highways with names
    """

    # Build the WHERE clause based on type filter
    type_conditions = []

    if type == "region":
        type_conditions.append("(boundary = 'administrative' AND admin_level = '4')")
    elif type == "district":
        type_conditions.append("(boundary = 'administrative' AND admin_level = '5')")
    elif type == "ward":
        type_conditions.append("(boundary = 'administrative' AND admin_level = '9')")
    elif type == "street":
        type_conditions.append("(highway IS NOT NULL AND highway NOT IN ('motorway', 'trunk', 'primary', 'secondary'))")
    elif type is None:
        # Search all types
        type_conditions.append("(boundary = 'administrative' AND admin_level IN ('4', '5', '9'))")
        type_conditions.append("(highway IS NOT NULL AND highway NOT IN ('motorway', 'trunk', 'primary', 'secondary'))")

    type_filter = " OR ".join(type_conditions)

    # Query both point and polygon tables
    # For polygons, we use the centroid for distance calculation
    query = text(f"""
        WITH combined_results AS (
            -- Search in point table
            SELECT
                name,
                CASE
                    WHEN boundary = 'administrative' AND admin_level = '4' THEN 'region'
                    WHEN boundary = 'administrative' AND admin_level = '5' THEN 'district'
                    WHEN boundary = 'administrative' AND admin_level = '9' THEN 'ward'
                    WHEN highway IS NOT NULL THEN 'street'
                    ELSE 'other'
                END as type,
                admin_level,
                ST_Distance(
                    way::geography,
                    ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography
                ) / 1000.0 as distance_km,
                ST_Y(ST_Transform(way, 4326)) as latitude,
                ST_X(ST_Transform(way, 4326)) as longitude
            FROM planet_osm_point
            WHERE
                name IS NOT NULL
                AND ({type_filter})
                AND ST_DWithin(
                    way::geography,
                    ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography,
                    :radius * 1000
                )

            UNION ALL

            -- Search in polygon table (use centroid)
            SELECT
                name,
                CASE
                    WHEN boundary = 'administrative' AND admin_level = '4' THEN 'region'
                    WHEN boundary = 'administrative' AND admin_level = '5' THEN 'district'
                    WHEN boundary = 'administrative' AND admin_level = '9' THEN 'ward'
                    ELSE 'other'
                END as type,
                admin_level,
                ST_Distance(
                    ST_Centroid(way)::geography,
                    ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography
                ) / 1000.0 as distance_km,
                ST_Y(ST_Transform(ST_Centroid(way), 4326)) as latitude,
                ST_X(ST_Transform(ST_Centroid(way), 4326)) as longitude
            FROM planet_osm_polygon
            WHERE
                name IS NOT NULL
                AND boundary = 'administrative'
                AND admin_level IN ('4', '5', '9')
                AND ST_DWithin(
                    ST_Centroid(way)::geography,
                    ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography,
                    :radius * 1000
                )
        )
        SELECT DISTINCT ON (name, type) *
        FROM combined_results
        ORDER BY name, type, distance_km
        LIMIT :limit
    """)

    result = db.execute(
        query,
        {"lat": lat, "lng": lng, "radius": radius, "limit": limit}
    )

    locations = []
    for row in result:
        locations.append(LocationResult(
            name=row.name,
            type=row.type,
            admin_level=row.admin_level,
            distance_km=round(row.distance_km, 2),
            latitude=row.latitude,
            longitude=row.longitude
        ))

    # Sort by distance
    locations.sort(key=lambda x: x.distance_km)

    return locations


@router.get("/autocomplete", response_model=list[LocationResult])
def autocomplete_location(
    query: str = Query(..., min_length=2, description="Search query (name prefix)"),
    type: Optional[str] = Query(None, description="Filter by type: region, district, ward, street"),
    limit: int = Query(20, ge=1, le=100),
    lat: Optional[float] = Query(None, description="User latitude for distance-based filtering"),
    lng: Optional[float] = Query(None, description="User longitude for distance-based filtering"),
    radius: float = Query(50.0, ge=1, le=500, description="Search radius in kilometers"),
    district: Optional[str] = Query(None, description="Filter by district name"),
    db: Session = Depends(deps.get_db_session),
):
    """
    Autocomplete search for locations by name prefix using denormalized table.
    Searches across streets, wards, districts, and regions.
    Returns hierarchical display: street:ward:district:region

    Optionally filters by distance if lat/lng provided.
    Optionally filters by district name if district provided.
    """

    # Build type filter
    type_filter = ""
    if type:
        type_filter = "AND type = :type"

    # Build district filter
    district_filter = ""
    if district:
        district_filter = "AND district_name = :district"

    # Build distance filter if coordinates provided
    distance_filter = ""
    distance_calc = "0.0 as distance_km"
    order_by = "rank, name"

    if lat is not None and lng is not None:
        distance_filter = """
            AND ST_DWithin(
                geom,
                ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography,
                :radius * 1000
            )
        """
        distance_calc = "ST_Distance(geom, ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography) / 1000.0 as distance_km"
        order_by = "rank, distance_km, name"

    # Simple, fast query using denormalized table
    sql_query = text(f"""
        SELECT
            name,
            type,
            admin_level,
            display_name,
            latitude,
            longitude,
            {distance_calc},
            CASE
                WHEN LOWER(name) = LOWER(:query) THEN 1
                WHEN LOWER(name) LIKE LOWER(:query) || '%' THEN 2
                ELSE 3
            END as rank
        FROM locations_search
        WHERE
            (name ILIKE :query || '%' OR name ILIKE '%' || :query || '%')
            {type_filter}
            {district_filter}
            {distance_filter}
        ORDER BY {order_by}
        LIMIT :limit
    """)

    params = {"query": query, "limit": limit}
    if type:
        params["type"] = type
    if district:
        params["district"] = district
    if lat is not None and lng is not None:
        params["lat"] = lat
        params["lng"] = lng
        params["radius"] = radius

    result = db.execute(sql_query, params)

    locations = []
    for row in result:
        locations.append(LocationResult(
            name=row.name,
            type=row.type,
            admin_level=row.admin_level,
            distance_km=round(row.distance_km, 2) if hasattr(row, 'distance_km') else 0.0,
            latitude=row.latitude,
            longitude=row.longitude,
            display_name=row.display_name
        ))

    return locations


@router.get("/districts", response_model=list[LocationResult])
def get_districts_for_selection(
    db: Session = Depends(deps.get_db_session),
):
    """
    Get list of districts with their regions for location selection dropdown.
    Returns districts sorted by region then district name.
    """

    query = text("""
        SELECT DISTINCT ON (name, region_name)
            name,
            type,
            admin_level,
            display_name,
            latitude,
            longitude,
            region_name
        FROM locations_search
        WHERE type = 'district'
          AND region_name IS NOT NULL
        ORDER BY region_name, name
    """)

    result = db.execute(query)

    locations = []
    for row in result:
        locations.append(LocationResult(
            name=row.name,
            type=row.type,
            admin_level=row.admin_level,
            distance_km=0.0,
            latitude=row.latitude,
            longitude=row.longitude,
            display_name=f"{row.name} : {row.region_name}"  # Format: "Ilala : Dar es-Salaam"
        ))

    return locations


@router.get("/reverse-geocode", response_model=dict)
def reverse_geocode(
    lat: float = Query(..., description="Latitude"),
    lng: float = Query(..., description="Longitude"),
    db: Session = Depends(deps.get_db_session),
):
    """
    Reverse geocode a point to get the administrative hierarchy.
    Returns the region, district, and ward containing the point.
    """

    query = text("""
        SELECT
            name,
            CASE
                WHEN admin_level = '4' THEN 'region'
                WHEN admin_level = '5' THEN 'district'
                WHEN admin_level = '9' THEN 'ward'
                ELSE 'other'
            END as type,
            admin_level
        FROM planet_osm_polygon
        WHERE
            boundary = 'administrative'
            AND admin_level IN ('4', '5', '9')
            AND ST_Contains(
                way,
                ST_Transform(ST_SetSRID(ST_MakePoint(:lng, :lat), 4326), 3857)
            )
        ORDER BY admin_level::int DESC
    """)

    result = db.execute(query, {"lat": lat, "lng": lng})

    hierarchy = {
        "region": None,
        "district": None,
        "ward": None
    }

    for row in result:
        hierarchy[row.type] = row.name

    return hierarchy


class DatabaseMetadata(BaseModel):
    """Metadata about the offline locations database"""
    version: str
    exported_at: str
    total_records: int
    size_bytes: int
    download_url: str


@router.get("/database/metadata", response_model=DatabaseMetadata)
def get_database_metadata():
    """
    Get metadata about the offline locations database.
    Returns version, export timestamp, size, and download URL.
    """
    import sqlite3

    # Use absolute path from working directory
    db_path = Path("/app/static/locations.db")
    if not db_path.exists():
        # Fallback to relative path for local development
        db_path = Path(__file__).resolve().parent.parent.parent.parent / "static" / "locations.db"

    if not db_path.exists():
        raise HTTPException(status_code=404, detail="Database file not found")

    # Get file size
    size_bytes = db_path.stat().st_size

    # Read metadata from SQLite
    conn = sqlite3.connect(str(db_path))
    cursor = conn.cursor()

    metadata = {}
    cursor.execute("SELECT key, value FROM metadata")
    for row in cursor.fetchall():
        metadata[row[0]] = row[1]

    conn.close()

    return DatabaseMetadata(
        version=metadata.get("version", "1.0"),
        exported_at=metadata.get("exported_at", ""),
        total_records=int(metadata.get("total_records", 0)),
        size_bytes=size_bytes,
        download_url="/static/locations.db"
    )


@router.get("/database/download")
def download_database():
    """
    Download the offline locations SQLite database.
    This is a 2-3 MB file containing all Tanzania locations for offline use.
    """
    # Use absolute path from working directory
    db_path = Path("/app/static/locations.db")
    if not db_path.exists():
        # Fallback to relative path for local development
        db_path = Path(__file__).resolve().parent.parent.parent.parent / "static" / "locations.db"

    if not db_path.exists():
        raise HTTPException(status_code=404, detail="Database file not found")

    return FileResponse(
        path=str(db_path),
        media_type="application/x-sqlite3",
        filename="locations.db",
        headers={
            "Content-Disposition": "attachment; filename=locations.db"
        }
    )
