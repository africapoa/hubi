# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Hubi is a Tanzania-focused local services marketplace connecting customers with service providers. The repository contains:
- **Android native app** (Kotlin + Jetpack Compose) - Primary focus (in `Hubi/`)
- **FastAPI backend** (Python + PostgreSQL + PostGIS)
- **React Native app** (planned/legacy - in `mobile/`)

**Current development focus:** Android Kotlin app with OTP authentication, provider discovery, booking flow, and provider registration.

---

## ⚠️ CRITICAL: Localization System

**🚨 NEVER HARDCODE UI TEXT! 🚨**

This app uses a **JSON-based localization system** for all user-facing text.

### **Rules:**

1. **ALL user-facing text MUST go in JSON files:**
   - `Hubi/app/src/main/assets/swahili.json` (Swahili - default)
   - `Hubi/app/src/main/assets/english.json` (English)

2. **Use `Lang.str()` for ALL UI text:**
   ```kotlin
   // ❌ WRONG - Hardcoded text
   Text("Karibu!")
   Text("Watoa huduma")

   // ✅ CORRECT - Use Lang.str()
   Text(Lang.str("login.welcome"))
   Text(Lang.str("discover.sections.providers"))
   ```

3. **For text with placeholders:**
   ```kotlin
   // JSON: "common.distance": "{km} km"
   Lang.str("common.distance", "km" to 5)  // Returns "5 km"

   // JSON: "map.titleNearby": "Karibu na {area}"
   Lang.str("map.titleNearby", "area" to "Kimara")  // Returns "Karibu na Kimara"
   ```

4. **When adding new UI text:**
   - Add to BOTH `swahili.json` AND `english.json`
   - Use descriptive dot-notation keys (e.g., `"booking.fields.description.label"`)
   - Keep the same structure in both files

5. **Language switching:**
   - Users can switch language in Profile → "Lugha / Language"
   - Changes persist across app restarts
   - Entire UI updates automatically

### **Quick Reference:**

| Task | Location | Example |
|------|----------|---------|
| Add new text | `assets/swahili.json` + `assets/english.json` | `"button.save": "Hifadhi"` |
| Use in code | `Lang.str("key")` | `Text(Lang.str("button.save"))` |
| With placeholder | `Lang.str("key", "var" to value)` | `Lang.str("common.distance", "km" to 5)` |

**See:** `Lang.kt` for implementation details.

---

## Build & Development Commands

### Android App (Primary)

```bash
cd Hubi

# Build debug APK
./gradlew :app:assembleDebug

# Install to connected device/emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Quick install (build + install)
./gradlew :app:assembleDebug && adb install -r app/build/outputs/apk/debug/app-debug.apk

# Clean build
./gradlew clean

# Run tests
./gradlew test

# Start app on device
adb shell am start -n com.africapoa.hubi/.MainActivity

# Take screenshot (always save to design/screenshot.png)
adb exec-out screencap -p > /home/n2/Desktop/hubi/design/screenshot.png
```

### Backend API

```bash
# Start all services (backend, PostgreSQL, Redis)
make dev

# Stop services
make stop

# Run database migrations
make migrate

# Access backend shell
make backend-shell

# View logs
make logs

# Restart backend only
docker-compose -f infra/docker-compose.yml restart backend
```

**Backend URL:** `http://192.168.100.8:8000` (local network) or `http://10.0.2.2:8000` (Android emulator)

## Architecture

### Android App State Management

**Single-Activity Architecture:** All navigation in `MainActivity.kt` using Jetpack Compose Navigation with `rememberSaveable` for screen state.

**Data Flow:**
1. **UserPreferences** (DataStore) - Persists auth tokens, user profile, role
2. **Repositories** - Network calls via bare HttpURLConnection (no Retrofit/OkHttp)
3. **State hoisting** - All mutable state lives in MainActivity, passed down to screens as parameters

**Key Pattern:**
```kotlin
// MainActivity holds navigation state
var currentScreen by rememberSaveable { mutableStateOf(Screen.Login) }

// Screens are composables with callbacks
LoginScreen(
    onLoginSuccess = { currentScreen = Screen.Discover }
)
```

**No ViewModels** - State managed directly in Composable functions with `remember` and `rememberSaveable`.

### Authentication Flow

**OTP-based SMS authentication** using Android SMS Retriever API (no permissions required):

1. User enters phone number
2. Backend sends OTP via SMS with app signature `HH6kbWypgS5`
3. SMS Retriever auto-fills OTP code
4. Backend returns JWT access token (30min) + refresh token (14 days)
5. Tokens stored in DataStore via `UserPreferences`

**Critical Issue:** Access tokens expire after 30 minutes but no automatic refresh is implemented. See `TODO_AUTH_REFRESH.md` for implementation plan.

### Provider Registration Flow

Multi-step form with progressive disclosure:

1. **Service Type Selection:** Mobile (goes to customer) vs Fixed location (customer comes to provider)
2. **Business Details:** Name, phone, address (conditionally shown)
3. **Service Offerings:** Category, availability times, service items with prices
4. **Bio Generation:** Auto-generated from service offerings

**Service Offering Editor Pattern:**
- Guided input fields with natural language parsing
- Progressive hints ("Andika jina la huduma", "Ongeza muda", etc.)
- Auto-confirmation when complete
- Edit-in-place for confirmed fields

**Example:** Time input accepts "saa 7 mpaka 18" or "07:00 mpaka 18:00" and parses to structured format.

### Data Repositories

**Location:** `Hubi/app/src/main/java/com/africapoa/hubi/data/`

All repositories follow the pattern:
```kotlin
class SomeRepository(private val context: Context) {
    suspend fun fetchData(): Result<Data> {
        // Direct HttpURLConnection usage
        // No OkHttp, Retrofit, or Ktor
    }
}
```

**Key repositories:**
- `auth/AuthRepository.kt` - OTP login, registration, token management
- `DiscoveryRepository.kt` - Provider search and filtering
- `booking/BookingRepository.kt` - Job creation and management
- `repository/ProviderDashboardRepository.kt` - Provider stats

### UI Patterns

**Screens:** `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/`

**Common UI components:**
- `SearchableDropdown` - Custom dropdown with search, used for category selection
- `InfoListItem` - Display confirmed data with edit button
- `IconActions` - Reusable icon button actions (Edit, Delete)

**Navigation pattern:**
```kotlin
when (currentScreen) {
    Screen.Login -> LoginScreen(onLoginSuccess = { ... })
    Screen.Discover -> DiscoverScreen(onProviderClick = { ... })
    // etc.
}
```

**Back button handling:**
```kotlin
BackHandler(enabled = currentScreen != Screen.Login) {
    currentScreen = previousScreen()
}
```

### Backend API Structure

**Base URL:** `/v1/`

**Key endpoints:**
- `POST /auth/send-otp` - Initiate OTP flow
- `POST /auth/verify-otp` - Verify OTP and get tokens
- `POST /auth/register-as-provider` - Provider registration
- `GET /discovery/search` - Search providers
- `POST /jobs/create` - Create booking

**Authentication:** Bearer token in `Authorization` header

**Response format:**
```json
{
  "data": { ... },
  "error": null
}
```

### Database Schema

**PostgreSQL with PostGIS** for geospatial queries.

**Key tables:**
- `users` - User accounts (customers + providers)
- `provider_profiles` - Provider business details, location (lat/lng), service types
- `service_offerings` - Provider service categories, items, pricing
- `jobs` - Booking requests with status tracking
- `otps` - One-time password records

**Service types:**
- `accepts_home_visits` - Provider goes to customer
- `accepts_at_location` - Customer goes to provider location
- Providers can have both enabled

## Important Patterns & Conventions

### Swahili UI Text

All user-facing text is in Swahili:
- "Huduma" = Service
- "Mtoa Huduma" = Service Provider
- "Kuanzia" / "Mpaka" = From / To (for times)
- "Wasilisha" = Submit
- "Badilisha" = Change/Edit

Use "mpaka" (not "mapaka") for "to/until".

### Natural Language Input Parsing

**Pattern:** Guided input with progressive hints
```kotlin
fun getInputGuidance(text: String): String {
    if (text.isEmpty()) return "Andika jina..."
    if (hasName && !hasDuration) return "Ongeza muda (mfano: masaa 2)"
    if (hasName && hasDuration && !hasPrice) return "Ongeza bei (mfano: 50000)"
    return "✓ Kamili - bonyeza Done"
}
```

**Time parsing:** Supports "saa 7 mpaka 18", "7 mpaka 18", "07:00 mpaka 18:00"
**Duration parsing:** Supports "masaa 2", "dakika 30", "siku 5", abbreviations "dk", "wk", "sk"
**Price parsing:** Supports "50000", "sh 5000", "tsh 5000"

### Screenshot Management

**Always save screenshots to:** `/home/n2/Desktop/hubi/design/screenshot.png`

This is the canonical location for all UI testing screenshots.

### State Persistence

**UserPreferences (DataStore):**
```kotlin
val userPreferences = UserPreferences(context)

// Save
userPreferences.saveAuthToken(token)
userPreferences.setUserRole(role)

// Read (as Flow)
val profile by userPreferences.profile.collectAsState(initial = UserProfile())
```

**Fields:**
- `authToken` - JWT access token
- `userRole` - "customer" or "provider"
- `profile` - Name, email, phone, photo URL

## Critical Issues & TODOs

### High Priority: Automatic Token Refresh

**Problem:** Access tokens expire after 30 minutes, causing "Invalid authentication" errors.

**Solution:** Implement HTTP interceptor to:
1. Detect 401 responses
2. Automatically refresh token using refresh token endpoint
3. Retry failed requests with new access token
4. Proactively refresh every ~25 minutes in background

**See:** `TODO_AUTH_REFRESH.md` for detailed implementation plan

**Files to modify:**
- `data/auth/AuthRepository.kt` - Add refresh logic
- Network layer - Add interceptor (requires introducing OkHttp or similar)
- `preferences/UserPreferences.kt` - Store token expiry timestamps

### Known Bugs

**Subservices editing not working:** Edit button on confirmed service items doesn't switch back to edit mode. Multiple state management approaches tried, all failed. Needs fundamental refactor of nested state handling in `ServiceOfferingEditor.kt`.

## Testing

### Android Testing

```bash
# Unit tests
cd Hubi
./gradlew test

# Test on device
adb logcat -c  # Clear logs
adb logcat | grep "YourTag"  # Filter logs
```

### Backend Testing

```bash
make test  # Runs pytest in Docker container
```

## Configuration

### Backend Environment

**File:** `backend/.env`

```env
DATABASE_URL=postgresql+psycopg://hubi_dev:hubi_dev@postgres:5432/hubi_dev
JWT_SECRET=dev
JWT_ACCESS_EXP_MINUTES=30
JWT_REFRESH_EXP_MINUTES=20160  # 14 days
OTP_SMS_PROVIDER=mock  # Use "mock" for development
```

### Android Build

**File:** `Hubi/local.properties` (not in git)

```properties
sdk.dir=/path/to/Android/Sdk
API_URL=http://192.168.100.8:8000  # Backend URL
```

**SMS Retriever API:**
- App signature: `HH6kbWypgS5`
- Required SMS format: `<#> Hubi OTP yako ni: {code}\n\nHH6kbWypgS5`

## Session Notes

**See `SESSION_SUMMARY.md`** for detailed history of recent development sessions, current work in progress, and context for understanding uncommitted changes.

This file is updated after each significant development session and contains:
- Current status and active features
- Uncommitted changes with explanations
- Known issues with attempted solutions
- Architecture decisions and patterns
