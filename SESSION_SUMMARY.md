# Hubi Android App - Current Status
**Last Updated:** 2025-11-15
**Branch:** dev
**Status:** ✅ Authentication & Location Database Ready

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
- **Subservices editing bug** - Edit button on confirmed service items doesn't switch back to edit mode. Nested state changes not triggering recomposition.

### Non-Critical
- Deprecation warnings in ProviderRegistrationScreen.kt, PaymentsScreen.kt

---

## 🎯 Next Priorities

### 1. Fix Subservices Editing
**Issue:** Edit button doesn't work on confirmed service items
**Status:** BLOCKED - Multiple approaches tried, all failed
**Needs:** Different approach - possibly refactor state structure

### 2. Service Type Filtering
- Add filter chips: "Anakuja", "Unaenda", "Zote"
- Filter providers by service type
- Update map markers with different colors

### 3. Enhanced Booking Flow
- Different UX for mobile vs fixed-location providers
- Show provider address and map for fixed-location services
- Appointment time picker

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

### jobs
- `service_location_type` - 'customer_location' or 'provider_location'
- `appointment_time` - Scheduled appointment

---

## Key Files

### Android
```
Hubi/app/src/main/java/com/africapoa/hubi/
├── MainActivity.kt                    # Navigation, token refresh, location DB init
├── data/
│   ├── auth/AuthRepository.kt         # OTP auth, token refresh
│   ├── location/LocationDatabase.kt   # Offline location autocomplete
│   ├── DiscoveryRepository.kt         # Provider search
│   └── booking/BookingRepository.kt   # Booking management
├── ui/screens/
│   ├── LoginScreen.kt                 # OTP login
│   ├── ProviderRegistrationScreen.kt  # Provider registration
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
│   ├── discovery.py                   # Provider search
│   └── jobs.py                        # Booking management
├── models/
│   ├── user.py                        # User & provider profiles
│   └── job.py                         # Jobs
└── config.py                          # Token lifetimes, config
```
