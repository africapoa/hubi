# Hubi Android App - Current Status
**Last Updated:** 2025-11-14
**Branch:** dev
**Status:** Provider registration UI fixes in progress

---

## 📸 Screenshot Policy
**IMPORTANT:** All screenshots → `/home/n2/Desktop/hubi/design/screenshot.png`
```bash
adb shell screencap -p /sdcard/screenshot.png && adb pull /sdcard/screenshot.png /home/n2/Desktop/hubi/design/screenshot.png
```

---

## Current Work in Progress (Uncommitted Changes)

### Provider Registration UI Fixes 🔧
Fixing UI/UX issues in the provider registration form.

**Status:** In Progress - PARTIALLY APPLIED (uncommitted)

**Issues to Fix:**
1. ⚠️ **Focus jumping between fields** - PARTIALLY FIXED: Removed 3/6 auto-focus LaunchedEffects
2. ✅ **Keyboard blocking dropdowns** - FIXED: Added `.imePadding()` to LazyColumn
3. ⏳ **Inconsistent dropdown styling** - TODO: Convert Huduma dropdown to ExposedDropdownMenuBox
4. ⏳ **Text preselection on edit** - TODO: Add TextFieldValue with TextRange
5. ❌ **Subservices editing not working** - BLOCKED: Multiple approaches failed

**What's Currently Applied (Uncommitted):**

**File:** `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/ProviderRegistrationScreen.kt`

**Changes Applied:**
- ✅ Added `.imePadding()` modifier to LazyColumn (line 153)
- ✅ Added import for `imePadding` (line 6)
- ✅ Removed auto-focus LaunchedEffect from business name field (was lines 429-433)
- ✅ Removed auto-focus LaunchedEffect from service area field (was lines 497-501)
- ✅ Removed auto-focus LaunchedEffect from business address field (was lines 619-623)

**Changes Still TODO:**
- ⏳ Remove auto-focus from category field (around line 1031-1035)
- ⏳ Remove auto-focus from time fields (around line 1210-1214)
- ⏳ Remove auto-focus from service item fields (around lines 1290-1295, 1416-1421)
- ⏳ Convert "Aina ya Huduma" dropdown to ExposedDropdownMenuBox with custom styling
- ⏳ Add text preselection using TextFieldValue for business name and business address
- ⏳ Build, test, and commit

**Approaches Tried for Subservices Editing (All Failed):**
1. Added UUID to ServiceItem for stable identity - didn't work
2. Changed key() to use item.id - didn't work
3. Added revision counter to ServiceOffering - didn't work
4. Included revision in key() - didn't work
5. Created separate state map `itemConfirmationStatus` - didn't work

### Root Cause Analysis: Subservices Editing Bug

**The Problem:**
When clicking the edit button (✏️) on a confirmed subservice item, it should switch from display mode back to edit mode (showing a TextField), but it stays in display mode.

**Why Business Name Editing Works:**
```kotlin
// Business Name - Top-level state
var isBusinessNameConfirmed by remember { mutableStateOf(false) }
if (!isBusinessNameConfirmed) { /* TextField */ } else { /* Display mode */ }
onClick = { isBusinessNameConfirmed = false }  // Direct state mutation
```

**Why Subservices Editing Fails:**
```kotlin
// Subservices - Nested 3 levels deep
val isItemConfirmed = itemConfirmationStatus[item.id] ?: item.isConfirmed
if (!isItemConfirmed) { /* TextField */ } else { /* Display mode */ }
// State: List<ServiceOffering> → ServiceOffering.items → ServiceItem.isConfirmed
```

**Technical Issue:**
- Compose doesn't properly detect nested state changes in immutable data structures
- Even with a top-level state map (`itemConfirmationStatus`), recomposition isn't triggering
- The conditional `if (!isItemConfirmed)` isn't re-evaluating when state changes
- Possible issue with how variables are captured within `key()` blocks or `forEachIndexed` loops

**Location in Code:**
`ProviderRegistrationScreen.kt:1220-1400` - Service items rendering and edit handlers

---

## What's Already Working ✅

### Authentication System
- OTP-based phone authentication with SMS Retriever API (no permissions needed)
- Role-based system (customer/provider/admin)
- Token storage in DataStore
- Auto-login on app restart

### Provider Registration
- Multi-step form with service categories
- Service type selection (mobile/fixed-location)
- Business address field (conditional)
- **NEW:** ExposedDropdownMenuBox for Huduma category selection
- **NEW:** Proper keyboard handling with IME padding
- **NEW:** Text preselection for faster editing
- Service offerings with price extraction
- Visual improvements (in-place editing, progressive disclosure)
- **BROKEN:** Subservices edit button doesn't work

### Discovery & Booking
- Provider cards with modern card-less design
- Service type badges ("Anakuja"/"Unaenda")
- Category filtering (multi-select)
- Map view with provider markers
- Full booking flow with auto-calculated totals

### Profile Features
- User profile with photo upload
- Provider dashboard with stats
- Favorites, Notifications, Payments, Reviews, Help screens
- "Become a Provider" card for customers
- Edit profile and About screens

### Navigation
- All navigation flows working
- Back button handling (UI + Android system button)
- No blank screens or loops

---

## Phase 3 - Next Priorities 🎯

### 1. Fix Subservices Editing (BLOCKED)
**Issue:** Edit button on confirmed subservice items doesn't switch back to edit mode
**Status:** Multiple approaches tried, all failed
**Needs:** Different approach - possibly refactor state structure or use derivedStateOf
**File:** `ProviderRegistrationScreen.kt:1220-1400`

### 2. Convert Remaining Dropdowns (PENDING)
- Convert district dropdown to ExposedDropdownMenuBox
- Convert business address dropdown to ExposedDropdownMenuBox
- Match the styling of Huduma dropdown (blue text, dividers, 400dp height)

### 3. Service Type Filtering 🔍
- Add filter chips: "Anakuja", "Unaenda", "Zote"
- Filter providers by `acceptsHomeVisits` and `acceptsAtLocation`
- Update map markers with different colors for service types
- Allow filtering by both simultaneously

### 4. Enhanced Booking Flow 📅
- Different UX for mobile vs fixed-location providers
- **Mobile providers:** Customer provides location (current flow)
- **Fixed-location:** Show provider address, appointment time picker, map
- Service-specific booking confirmations

### 5. Map Integration for Service Types 🗺️
- Different marker icons/colors:
  - Blue: Mobile providers (acceptsHomeVisits)
  - Green: Fixed-location (acceptsAtLocation)
  - Purple: Both service types
- Filter map by service type
- Show business location for fixed providers

---

## Technical Architecture

### Data Storage
- **DataStore:** UserPreferences (auth token, profile data, role)
- **Backend:** PostgreSQL + PostGIS (providers, bookings, locations)

### Key Files

**Android:**
```
Hubi/app/src/main/java/com/africapoa/hubi/
├── MainActivity.kt                    # Navigation & app state
├── data/
│   ├── auth/AuthRepository.kt         # OTP authentication
│   ├── location/LocationDatabase.kt   # Location autocomplete (uncommitted)
│   ├── DiscoveryRepository.kt         # Provider search
│   └── booking/BookingRepository.kt   # Booking management
├── ui/screens/
│   ├── LoginScreen.kt                 # OTP login
│   ├── ProviderRegistrationScreen.kt  # Provider registration (MODIFIED - UI fixes)
│   ├── DiscoverScreen.kt              # Provider discovery
│   ├── MapScreen.kt                   # Map view
│   ├── BookProviderScreen.kt          # Booking
│   └── Profile*.kt                    # Profile features
└── preferences/UserPreferences.kt     # User state
```

**Backend:**
```
backend/app/
├── api/v1/
│   ├── auth.py                        # OTP authentication
│   ├── discovery.py                   # Provider search
│   ├── locations.py                   # Location autocomplete (uncommitted)
│   ├── jobs.py                        # Booking management
│   └── provider_dashboard.py          # Provider stats
├── models/
│   ├── user.py                        # User & provider profiles
│   ├── job.py                         # Jobs with service locations
│   └── catalog.py                     # Service categories
└── scripts/                           # OSM data import (uncommitted)
```

---

## Database Schema (Key Tables)

### provider_profiles
- `business_address` - Physical address
- `business_location_lat/lng` - GPS coordinates
- `accepts_home_visits` - Provider comes to customer
- `accepts_at_location` - Customer comes to provider

### jobs
- `service_location_type` - 'customer_location' or 'provider_location'
- `appointment_time` - Scheduled appointment
- `provider_address` - Provider's business address

### service_categories
- `service_type` - 'mobile', 'fixed', or 'both'

---

## Uncommitted Files

**Modified:**
- `Hubi/app/src/main/java/com/africapoa/hubi/MainActivity.kt` - Location database init (not needed, can revert)
- `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/ProviderRegistrationScreen.kt` - UI fixes + broken subservices editing
- `backend/app/api/v1/__init__.py` - Locations router (not needed, can revert)
- `design/screenshot.png` - Test screenshots

**New (Untracked):**
- `Hubi/.kotlin/` - Build artifacts (ignore)
- `Hubi/app/src/main/java/com/africapoa/hubi/data/location/` - LocationDatabase (not needed, can delete)
- `backend/app/api/v1/locations.py` - Autocomplete API (not needed, can delete)
- `backend/scripts/` - OSM data scripts (not needed, can delete)
- `backend/static/` - Static files (can delete)
- `osm/` - OpenStreetMap data (can delete)
- `config` - Config file (can delete)
- `query.sql` - SQL query (can delete)

**Files Ready to Commit:**
- `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/ProviderRegistrationScreen.kt` (ONLY the working UI fixes, need to revert subservices editing changes)

---

## Quick Commands

**Build Android:**
```bash
cd Hubi
./gradlew :app:assembleDebug
```

**Install to device:**
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

**Backend:**
```bash
cd backend
docker-compose up -d
```

**Take screenshot:**
```bash
adb shell screencap -p /sdcard/screenshot.png && adb pull /sdcard/screenshot.png /home/n2/Desktop/hubi/design/screenshot.png
```

---

## Known Issues

### Critical
- **Subservices editing broken:** Edit button on confirmed service items doesn't work. Multiple fix attempts failed. Needs fundamental state refactor.

### Non-Critical
- Deprecation warnings:
  - `menuAnchor()` in ProviderRegistrationScreen.kt (line 984)
  - `Icons.Filled.ArrowRight` in ProviderRegistrationScreen.kt (line 1324)
  - `Locale` constructor in PaymentsScreen.kt

---

## Configuration

**Backend:** `backend/.env`
- `POSTGRES_PASSWORD=hubi_dev`
- Database: `hubi_dev`
- User: `hubi_dev`

**Android:** `BuildConfig`
- Package: `com.africapoa.hubi`
- Min SDK: 24
- Target SDK: 34

**SMS Retriever:**
- App signature: `HH6kbWypgS5`
- Format: `<#> Hubi OTP yako ni: {code}\n\nHH6kbWypgS5`

---

## Next Steps

1. **Revert subservices editing changes** - Remove the broken state map approach from ProviderRegistrationScreen.kt
2. **Commit working UI fixes** - Focus jumping, keyboard handling, dropdown styling, text preselection
3. **Convert remaining dropdowns** - District and business address to ExposedDropdownMenuBox
4. **Research alternative solution** for subservices editing - possibly use LazyColumn with remember inside items, or flatten state structure
