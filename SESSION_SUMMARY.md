# Hubi Android App - Current Status
**Last Updated:** 2025-11-25
**Branch:** main
**Status:** ✅ Service Offerings with Image Upload

---

## ✅ What's Working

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
- **Full edit capability** - Service items can be edited after confirmation via dual-state management
- **Per-item image upload** - Each service item can have its own image
- Image thumbnails displayed on service items with "Mpya" (New) badge
- Images upload to backend when provider registers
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
- **Provider registration failure** - Registration flow may fail, needs investigation

### Non-Critical
- Deprecation warnings in ServiceOfferingEditor.kt (Icons.Default.ArrowRight)

---

## 🎯 Current Session Progress

### ✅ Completed (2025-11-25)
1. **Image picker integration** - Android photo picker with `GetContent()` API
2. **Per-item image tracking** - Map of `Pair<offeringIndex, itemIndex>` to `Uri`
3. **Image display** - Thumbnails shown on service items with blue "Mpya" badge
4. **Backend integration** - Images upload to `/v1/service-offerings/{id}/images` endpoint
5. **ServiceOfferingsRepository** - Added `createServiceOffering()` method for backend API

### 🔄 In Progress
- Testing complete end-to-end flow (pick image → display → register → upload)
- Debugging provider registration failures

### 📋 Todo List
- [ ] Fix provider registration failure
- [ ] Test complete image upload flow end-to-end
- [ ] Migrate hardcoded discovery data to database

---

## 🏗️ Architecture Changes (This Session)

### Image Upload Flow
```kotlin
// 1. User clicks "Picha +" on a service item
onPickServiceImage(offeringIndex, itemIndex)

// 2. MainActivity tracks target and launches picker
_pendingImageTarget.value = Pair(offeringIndex, itemIndex)
serviceImagePickerLauncher.launch("image/*")

// 3. On image selected, store in map
_selectedServiceImages.value += (target to uri)

// 4. Display thumbnail on service item
LocalImageThumbnail(imageUri = selectedServiceImages[Pair(offeringIndex, itemIndex)])

// 5. On submit, upload for each service offering
serviceRepo.uploadServiceImage(
    offeringId = created.id,
    imageUri = uri,
    isPrimary = true
)
```

### Key Components Modified
- **MainActivity.kt** - Image picker state management with per-item tracking
- **ProviderRegistrationScreen.kt** - Pass selectedServiceImages map through component tree
- **ServiceOfferingEditor.kt** - Image display in confirmed service items
- **ServiceOfferingsRepository.kt** - Backend API integration for creating offerings and uploading images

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
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Quick build + install
./gradlew :app:assembleDebug && adb install -r app/build/outputs/apk/debug/app-debug.apk

# Clean build
./gradlew clean

# Start app
adb shell am start -n com.africapoa.hubi/.MainActivity

# Screenshot
adb exec-out screencap -p > /home/n2/Desktop/hubi/design/screenshot.png

# View logs
adb logcat | grep "ProviderRegistration\|ServiceOfferings\|MainActivity"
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

---

## Configuration

### Backend (`backend/app/config.py`)
- Access token: 7 days
- Refresh token: 1 year
- Database: `hubi_dev`
- User: `hubi_dev`

### Android (`BuildConfig`)
- Package: `com.africapoa.hubi`
- Min SDK: 24
- Target SDK: 34
- API URL: `http://192.168.100.8:8000`

### SMS Retriever
- App signature: `HH6kbWypgS5`
- Format: `<#> Hubi OTP yako ni: {code}\n\nHH6kbWypgS5`

---

## Database Schema (Key Tables)

### provider_profiles
- `accepts_home_visits` - Provider comes to customer
- `accepts_at_location` - Customer comes to provider
- `business_address` - Physical address
- `business_location_lat/lng` - GPS coordinates

### service_offerings
- `provider_profile_id` - FK to provider
- `category_id` - Service category
- `name`, `description`, `price_tsh`, `duration_minutes`
- `available_from`, `available_to` - Availability hours
- `is_active`, `display_order`

### service_offering_images
- `service_offering_id` - FK to service offering
- `image_url` - Path to uploaded image
- `caption`, `display_order`, `is_primary`
- `file_size_bytes`, `width_px`, `height_px`

### jobs
- `service_location_type` - 'customer_location' or 'provider_location'
- `appointment_time` - Scheduled appointment

---

## Key Files

### Android
```
Hubi/app/src/main/java/com/africapoa/hubi/
├── MainActivity.kt                    # Navigation, token refresh, image picker state
├── data/
│   ├── auth/AuthRepository.kt         # OTP auth, token refresh
│   ├── location/LocationDatabase.kt   # Offline location autocomplete
│   ├── DiscoveryRepository.kt         # Provider search
│   ├── ServiceOfferingsRepository.kt  # Service offerings CRUD, image upload
│   └── booking/BookingRepository.kt   # Booking management
├── ui/screens/
│   ├── LoginScreen.kt                 # OTP login
│   ├── ProviderRegistrationScreen.kt  # Provider registration with images
│   ├── ServiceOfferingEditor.kt       # Service offering UI components
│   ├── DiscoverScreen.kt              # Provider discovery
│   └── BookProviderScreen.kt          # Booking
└── preferences/UserPreferences.kt     # Auth tokens, user state
```

### Backend
```
backend/app/
├── api/v1/
│   ├── auth.py                        # OTP auth, token refresh
│   ├── locations.py                   # Location database API
│   ├── service_offerings.py           # Service offerings CRUD + image upload
│   ├── discovery.py                   # Provider search
│   └── jobs.py                        # Booking management
├── models/
│   ├── user.py                        # User & provider profiles
│   ├── service.py                     # Service offerings & images
│   └── job.py                         # Jobs
└── config.py                          # Token lifetimes, config
```

---

## API Endpoints (Service Offerings)

### POST `/v1/service-offerings/`
Create a new service offering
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

### POST `/v1/service-offerings/{offering_id}/images`
Upload image for a service offering (multipart/form-data)
- `file` - Image file (jpg, jpeg, png, webp, max 5MB)
- `caption` - Optional image caption
- `is_primary` - Boolean, mark as primary image

### GET `/v1/service-offerings/`
List current provider's service offerings

---

## Debugging Tips

### Image Upload Issues
```bash
# Check logs for image selection
adb logcat | grep "MainActivity.*Photo picker"

# Check service offerings creation
adb logcat | grep "ProviderRegistration.*Created service offering"

# Check image upload
adb logcat | grep "ProviderRegistration.*Uploaded image"

# Backend logs for image upload
docker logs hubi-backend | grep "service-offerings"
```

### Provider Registration Issues
```bash
# Android logs
adb logcat | grep "ProviderRegistration"

# Backend logs
docker logs hubi-backend --tail 100 | grep "register-as-provider"
```
