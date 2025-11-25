# Hubi Android App - Current Status
**Last Updated:** 2025-11-25
**Branch:** main
**Status:** ✅ Service Management Screen Complete

---

## ✅ What's Working

### Service Management System (NEW)
- **MyServicesScreen** - Complete service offerings management interface
  - View all provider's service offerings in clean list layout
  - Delete services with confirmation dialog
  - Edit button placeholder (not yet implemented)
  - FAB to add new services
  - Empty state, loading state, error state handling
  - Clean UI design:
    - White background, no cards
    - Descriptions shown as bullet points with gray arrows
    - Price and duration shown with icons
    - Availability times as bullets
    - Thin separators within services
    - Thick separators between services

- **ServiceOfferingsRepository** - Full CRUD operations
  - `createServiceOffering()` - Create new service
  - `getServiceOfferings()` - Fetch all offerings for current provider
  - `updateServiceOffering()` - Update existing offering
  - `deleteServiceOffering()` - Delete an offering
  - Image upload/delete/update methods (ready for use)

- **Backend API** - Service offerings endpoints
  - `POST /v1/service-offerings/` - Create offering
  - `GET /v1/service-offerings/` - List provider's offerings
  - `PUT /v1/service-offerings/{id}` - Update offering
  - `DELETE /v1/service-offerings/{id}` - Delete offering
  - Image management endpoints (available but not yet used in UI)

- **Database Migration** - `0006_add_service_offerings.py`
  - `service_offerings` table with all fields
  - `service_offering_images` table for photos
  - Foreign keys, indexes, and constraints

### Authentication System
- **Indefinite login** - Users stay logged in as long as they open app within 365 days
- **Automatic token refresh** on app startup (sliding sessions)
- Access tokens: 7 days (auto-refresh)
- Refresh tokens: 1 year
- OTP-based phone authentication with SMS Retriever API
- Role-based system (customer/provider/admin)

### Location Services
- **Offline location database** - 3,434 Tanzania locations (regions, districts, streets, bus stops)
- Auto-downloads on first login (~831KB)
- Autocomplete for business addresses
- Location-aware search with GPS proximity

### Provider Registration
- Multi-step form with service categories
- Service type selection (mobile/fixed-location)
- Business address field with location autocomplete
- Service offerings with natural language time input ("saa 7 mpaka 18")
- Automatic bio generation

### Discovery & Booking
- Provider cards with modern design
- Service type badges ("Anakuja"/"Unaenda")
- Category filtering (multi-select)
- Map view with provider markers
- Full booking flow with auto-calculated totals

### Profile Features
- User profile with photo upload
- Provider dashboard with stats
- Favorites, Notifications, Payments, Reviews, Help screens

---

## ⚠️ Known Issues

### Critical
- **Service creation in ProviderRegistrationScreen fails** - `ForgottenCoroutineScopeException`
  - Workaround: Add services directly via MyServicesScreen → Add button

### High Priority
- **Edit service functionality missing** - Edit button exists but not implemented
- **No image upload UI** - Backend methods exist but UI not built

### Non-Critical
- Subservices editing broken in ServiceOfferingEditor.kt
- Deprecation warnings for Icons.Default.ArrowForward

---

## 📋 TODO List

### High Priority

1. **Implement Edit Service Functionality** ⏸️
   - Create EditServiceScreen or reuse ProviderRegistrationScreen
   - Pre-populate form with existing service data
   - Call `updateServiceOffering()` API on save
   - **Files**: MyServicesScreen.kt:168, ServiceOfferingsRepository.kt:109

2. **Fix Service Creation Bug** ⏸️
   - Debug `ForgottenCoroutineScopeException` in ProviderRegistrationScreen
   - Services can't be created through registration flow
   - **File**: ProviderRegistrationScreen.kt (registration submission)

3. **Image Upload for Services** ⏸️
   - Implement UI for picking multiple images per service
   - Use `uploadServiceImage()` from ServiceOfferingsRepository
   - Show image gallery/carousel in MyServicesScreen
   - Set primary/cover image
   - **Files**: MyServicesScreen.kt, MainActivity.kt (image picker state)

4. **Automatic Token Refresh** ⏸️
   - Access tokens expire after 30 minutes
   - Implement HTTP interceptor or proactive refresh
   - See `TODO_AUTH_REFRESH.md` for detailed plan
   - **Files**: IOUtils.kt (HTTP layer), AuthRepository.kt

### Medium Priority

5. **Pull-to-Refresh** ⏸️
   - Add SwipeRefresh to MyServicesScreen
   - Currently requires navigating away and back to reload

6. **Search/Filter Services** ⏸️
   - Search bar in MyServicesScreen
   - Filter by category, active/inactive status

7. **Batch Operations** ⏸️
   - Multi-select services
   - Bulk delete, activate/deactivate

8. **Service Analytics** ⏸️
   - View count per service
   - Booking count
   - Revenue tracking

### Low Priority

9. **Service Versioning** ⏸️
   - Track price change history
   - Audit log for modifications

10. **Production Database Seeding** ⏸️
    - Production server has schema but no data
    - Decide on seed data strategy

---

## 🎯 Current Session Summary

### Completed Today (2025-11-25)
1. ✅ **MyServicesScreen** - Full UI for viewing/managing services
2. ✅ **ServiceOfferingsRepository** - CRUD operations for services
3. ✅ **Backend API** - Service offerings endpoints
4. ✅ **Database migration** - service_offerings and service_offering_images tables
5. ✅ **Clean UI design** - Bullets, icons, separators as requested
6. ✅ **Navigation integration** - Provider Dashboard → Huduma → MyServicesScreen
7. ✅ **Delete functionality** - With confirmation dialog
8. ✅ **Sample data** - Added 4 test services to local database

### Current Configuration
- **API URL**: Local development (`http://192.168.100.8:8000`)
- **Configured in**: `Hubi/local.properties`
- **Test Account**: `+255754021728` (Hassan Ahmed)
- **Sample Services**: 4 electrical/construction services in local DB

---

## 🏗️ Architecture

### Service Management Flow
```
User taps "Huduma" button
  ↓
MainActivity navigates to Screen.MyServices
  ↓
MyServicesScreen loads via ServiceOfferingsRepository.getServiceOfferings()
  ↓
Services displayed in LazyColumn with edit/delete buttons
  ↓
Delete: Confirmation dialog → deleteServiceOffering() → remove from list
Edit: TODO - not yet implemented
Add: FAB → ProviderRegistrationScreen
```

### Data Layer
```
UI (MyServicesScreen)
  ↓
Repository (ServiceOfferingsRepository)
  ↓
Network (HttpURLConnection via IOUtils)
  ↓
Backend API (/v1/service-offerings/)
  ↓
Database (service_offerings table)
```

### State Management
- No ViewModels
- State hoisted to screen level with `remember`, `mutableStateOf`, `rememberCoroutineScope`
- Loading/error states managed locally
- Navigation handled via callbacks to MainActivity

---

## 📸 Screenshot Policy
**All screenshots:** `/home/n2/Desktop/hubi/design/screenshot.png`
```bash
adb exec-out screencap -p > /home/n2/Desktop/hubi/design/screenshot.png
```

---

## Quick Commands

### Android App
```bash
# Build & install
cd Hubi
./gradlew :app:assembleDebug && adb install -r app/build/outputs/apk/debug/app-debug.apk

# Clean build
./gradlew clean

# Start app
adb shell am start -n com.africapoa.hubi/.MainActivity

# Screenshot
adb exec-out screencap -p > /home/n2/Desktop/hubi/design/screenshot.png

# View logs
adb logcat | grep "ServiceOfferings\|MyServices"
```

### Backend API
```bash
# Start all services
make dev

# Stop services
make stop

# Restart backend only
docker-compose -f infra/docker-compose.yml restart backend

# View logs
docker logs hubi-backend --tail 50

# Health check
curl http://192.168.100.8:8000/healthz
```

**Backend URL:** `http://192.168.100.8:8000`

### Database Management
```bash
# Connect to local database
docker exec -i hubi-postgres psql -U hubi -d hubi

# Connect to production database
ssh oracle "docker exec -i hubi-postgres psql -U hubi_dev -d hubi_dev"

# Add sample service
docker exec -i hubi-postgres psql -U hubi -d hubi << 'EOF'
INSERT INTO service_offerings (provider_profile_id, category_id, name, description, price_tsh, duration_minutes, available_from, available_to, display_order, is_active)
VALUES (3, 2, 'Fundi wa umeme', 'Electrical repairs', 50000, 120, '07:00', '19:00', 0, true);
EOF
```

---

## Configuration

### Backend (`backend/app/config.py`)
- Access token: 7 days
- Refresh token: 1 year
- Database: `hubi` / `hubi_dev`
- User: `hubi` / `hubi_dev`

### Android (`BuildConfig`, `local.properties`)
- Package: `com.africapoa.hubi`
- Min SDK: 24
- Target SDK: 34
- API URL: `http://192.168.100.8:8000` (local) or `https://hubi.africapoa.com` (production)

### SMS Retriever
- App signature: `HH6kbWypgS5`
- Format: `<#> Hubi OTP yako ni: {code}\n\nHH6kbWypgS5`

---

## Database Schema (Key Tables)

### service_offerings
```sql
CREATE TABLE service_offerings (
    id SERIAL PRIMARY KEY,
    provider_profile_id INTEGER NOT NULL REFERENCES provider_profiles(id) ON DELETE CASCADE,
    category_id INTEGER REFERENCES service_categories(id),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    price_tsh INTEGER,
    duration_minutes INTEGER,
    available_from TIME,
    available_to TIME,
    display_order INTEGER DEFAULT 0,
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT now(),
    updated_at TIMESTAMP
);
```

### service_offering_images
```sql
CREATE TABLE service_offering_images (
    id SERIAL PRIMARY KEY,
    service_offering_id INTEGER NOT NULL REFERENCES service_offerings(id) ON DELETE CASCADE,
    image_url VARCHAR(512) NOT NULL,
    caption TEXT,
    display_order INTEGER DEFAULT 0,
    is_primary BOOLEAN DEFAULT false,
    file_size_bytes INTEGER,
    width_px INTEGER,
    height_px INTEGER,
    uploaded_at TIMESTAMP DEFAULT now()
);
```

---

## Key Files

### New Files (This Session)
```
Hubi/app/src/main/java/com/africapoa/hubi/
├── data/ServiceOfferingsRepository.kt      # CRUD operations + image upload
└── ui/screens/MyServicesScreen.kt          # Service management UI

backend/
├── app/api/v1/service_offerings.py         # API endpoints
├── app/models/service.py                   # Database models
├── app/schemas/service_offering.py         # Pydantic schemas
└── alembic/versions/0006_add_service_offerings.py  # Migration
```

### Modified Files
```
Hubi/app/src/main/java/com/africapoa/hubi/
├── MainActivity.kt                         # Added MyServices screen navigation
└── data/DiscoveryDtos.kt                   # Added ServiceImage model

backend/app/api/v1/__init__.py              # Registered service offerings router
```

### Other Important Files
```
Hubi/app/src/main/java/com/africapoa/hubi/
├── MainActivity.kt                         # Navigation, token refresh, state
├── data/
│   ├── auth/AuthRepository.kt              # OTP auth, token refresh
│   ├── location/LocationDatabase.kt        # Offline location autocomplete
│   ├── DiscoveryRepository.kt              # Provider search
│   └── booking/BookingRepository.kt        # Booking management
├── ui/screens/
│   ├── LoginScreen.kt                      # OTP login
│   ├── ProviderRegistrationScreen.kt       # Provider registration
│   ├── ServiceOfferingEditor.kt            # Service offering components
│   ├── DiscoverScreen.kt                   # Provider discovery
│   └── BookProviderScreen.kt               # Booking
└── preferences/UserPreferences.kt          # Auth tokens, user state
```

---

## API Endpoints

### Service Offerings

**POST `/v1/service-offerings/`** - Create service offering
```json
{
  "category_id": 1,
  "name": "Kusafisha vyumba",
  "description": "Usafi wa nyumba",
  "price_tsh": 50000,
  "duration_minutes": 120,
  "available_from": "07:00",
  "available_to": "18:00",
  "display_order": 0
}
```

**GET `/v1/service-offerings/`** - List current provider's offerings

**PUT `/v1/service-offerings/{id}`** - Update offering

**DELETE `/v1/service-offerings/{id}`** - Delete offering

**POST `/v1/service-offerings/{id}/images`** - Upload image (multipart/form-data)
- `file` - Image file (jpg, jpeg, png, webp, max 5MB)
- `caption` - Optional caption
- `is_primary` - Boolean, mark as primary

**DELETE `/v1/service-offerings/{offering_id}/images/{image_id}`** - Delete image

---

## Debugging Tips

### Service Management Issues
```bash
# Android logs for service fetching
adb logcat | grep "ServiceOfferingsRepo"

# Check API calls
adb logcat | grep "getJson\|postJson\|deleteJson"

# Backend logs
docker logs hubi-backend | grep "service-offerings"
```

### Database Queries
```sql
-- Check provider's services
SELECT so.id, so.name, so.price_tsh, pp.id as provider_profile_id
FROM service_offerings so
JOIN provider_profiles pp ON so.provider_profile_id = pp.id
JOIN users u ON pp.user_id = u.id
WHERE u.phone = '+255754021728';

-- Check images
SELECT * FROM service_offering_images WHERE service_offering_id = 1;
```

---

## Git Status
**Latest commit:**
```
commit 69b6761 feat: add service management screen for providers
```

**Branch:** main
**All changes committed:** ✅

---

## Next Session Priorities

1. **Implement edit functionality** - Most requested, currently just placeholder
2. **Fix service creation bug** - Blocking new service additions through registration
3. **Add image upload UI** - Backend ready, needs UI integration
4. **Token refresh** - Critical for production stability (30-min token expiry)
