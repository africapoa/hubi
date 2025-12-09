# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Context Management (Keep Sessions Lean)

- **File reads**: Use `limit: 50-100` lines, use `offset` for specific sections. Avoid reading entire large files.
- **Grep**: Use `-C 2` or `-C 3` context, not `-C 10`. Use `files_with_matches` first when exploring.
- **Logs**: Tight filters on `adb logcat`, small `tail` values (5-10 lines for build output).
- **Exploration**: Use `Task` tool with `subagent_type=Explore` for multi-step codebase searches.
- **Avoid re-reading**: Trust earlier reads unless file changed.

---

## Active Refactoring Task

**📋 See `refactor.md` for the complete UI refactoring plan.**

This is an active task to reduce the UI codebase from ~28k to ~16k lines (43% reduction). The plan includes:
- **Tier 2 (Current):** Unified Job Timeline - merge JobStatusScreen + ProviderJobDetailScreen
- **Tier 1:** Design System Foundation - HubiCard, HubiButton, HubiTextField
- **Tier 3:** Unified Profile Layout
- **Tier 4:** Unified Form Components

When working on refactoring:
1. Read `refactor.md` first for detailed instructions
2. Follow the step-by-step guide for the current tier
3. Update progress tracking in `refactor.md` as you complete steps
4. Run `./gradlew :app:compileDebugKotlin` after each change

---

## Project Overview

Hubi is a Tanzania-focused local services marketplace connecting customers with service providers. The repository contains:
- **Android native app** (Kotlin + Jetpack Compose) - Primary focus (in `Hubi/`)
- **FastAPI backend** (Python + PostgreSQL + PostGIS)
- **React Native app** (planned/legacy - in `mobile/`)

**Current development focus:** Android Kotlin app with OTP authentication, provider discovery, booking flow, and provider registration.

---

## Issue Tracking

**Use GitHub Issues** for tracking bugs, TODOs, and enhancements.

- **Repository:** `africapoa/hubi`
- **Create issues:** `gh issue create --repo africapoa/hubi --title "..." --body "..." --label "bug|enhancement"`
- **List issues:** `gh issue list --repo africapoa/hubi`
- **Reference in commits:** Use `fixes #123` or `closes #123` in commit messages

When you find a TODO in code or discover a bug, create a GitHub Issue instead of adding to markdown files.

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
# Endpoint to use as backend
Production API: https://hubi.africapoa.com
Deploy script: ./scripts/deploy-backend.sh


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

### Testing API Endpoints

The backend requires an API key for all requests. The key is defined in `Hubi/app/src/main/java/com/africapoa/hubi/utils/IOUtils.kt:486`:

```bash
# Hubi API Key (used in X-Hubi-API-Key header)
HUBI_API_KEY="0ade1553bb204353ea9bc6ecb9846cec6caa98fb8cb8e1bc0efb69ec46079a80"

# Example API call to production
curl -s "https://hubi.africapoa.com/v1/discovery" \
  -H "X-Hubi-API-Key: $HUBI_API_KEY"

# Example API call to local backend
curl -s "http://192.168.100.8:8000/v1/discovery" \
  -H "X-Hubi-API-Key: $HUBI_API_KEY"

# With auth token (for protected endpoints)
curl -s "https://hubi.africapoa.com/v1/provider/stats" \
  -H "X-Hubi-API-Key: $HUBI_API_KEY" \
  -H "Authorization: Bearer YOUR_TOKEN"
```

**Location of API key in code:** `IOUtils.kt` line 486, used via `hubiHeaders()` function which adds `X-Hubi-API-Key` header to all requests.

### Backend Deployment (Production)

**⚠️ CRITICAL: All backend code changes must go through GitHub Container Registry (GHCR)**

The production server pulls pre-built Docker images from GHCR. Code is NOT mounted as volumes. No CI/CD - images are built locally and pushed manually.

**Deployment workflow:**
1. Build image locally:
   ```bash
   cd /home/n2/Desktop/hubi/backend
   docker build -t ghcr.io/africapoa/hubi-backend:latest .
   ```
2. Push to GHCR:
   ```bash
   docker push ghcr.io/africapoa/hubi-backend:latest
   ```
3. On server, pull and restart:
   ```bash
   ssh oracle "cd .africapoa/web && docker compose pull hubi-backend hubi-worker hubi-scheduler && docker compose up -d"
   ```

**What IS mounted as volumes (config only):**
- `.env` file (environment variables)
- `firebase-credentials.json` (FCM credentials)
- `.secret` (SMS provider credentials)

**Do NOT:**
- Use `rsync` to sync code and expect it to work - code is baked into image
- Run `docker compose build` on server - there's no build context, it uses pre-built images
- Restart containers expecting code changes without pulling new image

**Server location:** `oracle:~/.africapoa/web/docker-compose.yml`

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

**MainViewModel** exists for auth and discovery state. Screen-level state uses `remember` and `rememberSaveable`.

### Authentication Flow

**OTP-based SMS authentication** using Android SMS Retriever API (no permissions required):

1. User enters phone number
2. Backend sends OTP via SMS with app signature `HH6kbWypgS5`
3. SMS Retriever auto-fills OTP code
4. Backend returns JWT access token (7 days) + refresh token (1 year)
5. Tokens stored in DataStore via `UserPreferences`
6. Auto-refresh on 401 implemented in `IOUtils.kt`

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

**Edge-to-edge cover photo pattern (immersive headers):**
```kotlin
Box(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        // Cover photo extends behind status bar
        Box(modifier = Modifier.fillMaxWidth().height(220.dp)) {
            AsyncImage(model = coverUrl, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            // Dark gradient overlay for status bar visibility
            Box(modifier = Modifier.fillMaxWidth().height(100.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent))))
        }
        // Content card overlaps cover
        Card(modifier = Modifier.offset(y = (-70).dp)) { ... }
    }
    // Floating back button
    IconButton(modifier = Modifier.statusBarsPadding().padding(8.dp)
        .shadow(4.dp, CircleShape).background(Color.Black.copy(alpha = 0.3f), CircleShape)) { ... }
}
```

**Dark navigation bar in full-screen dialogs:**
```kotlin
Dialog(
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {  // Fills behind system bars
        Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {  // Content with padding
            // Image/content here
        }
    }
}
```

**⚠️ Image URL Resolution (IMPORTANT):**

The backend API returns **relative URLs** for images (e.g., `/static/uploads/photos/user_3_xxx.jpg`). These MUST be converted to full URLs before displaying in the app.

**Use `MainViewModel.toFullUrl()` for ALL image URLs:**
```kotlin
// ❌ WRONG - Relative URLs won't load
Avatar(imageUrl = provider.photoUrl)  // "/static/uploads/photos/..."

// ✅ CORRECT - Use MainViewModel.toFullUrl()
Avatar(imageUrl = MainViewModel.toFullUrl(provider.photoUrl))  // "https://hubi.africapoa.com/static/..."
```

**When parsing API responses, always resolve URLs in the repository:**
```kotlin
BookingListItem(
    providerPhotoUrl = MainViewModel.toFullUrl(provider.photoUrl),
    ...
)
```

**Available helpers:**
- `MainViewModel.toFullUrl(url)` - Generic helper (recommended)
- `resolveImageUrl(baseUrl, url)` in DiscoveryRepository - Local helper with explicit base URL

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
- `users` - User accounts (customers + providers), **avatar_url**, **cover_photo_url**
- `provider_profiles` - Provider business details, location (lat/lng), service types (also has cover_photo_url as fallback)
- `service_offerings` - Provider service categories, items, pricing
- `service_offering_images` - Portfolio images for each service offering
- `jobs` - Booking requests with status tracking
- `otps` - One-time password records

**⚠️ IMPORTANT: Image URL handling:**
- Cover photo is in `users.cover_photo_url` (primary) with fallback to `provider_profiles.cover_photo_url`
- All image URLs are stored as **relative paths** (e.g., `/static/uploads/photos/...`)
- Backend must use `to_full_url()` from `app/config.py` to convert to full URLs for API responses
- Android uses `BuildConfig.API_URL` as base for relative URLs

**Service types:**
- `accepts_home_visits` - Provider goes to customer
- `accepts_at_location` - Customer goes to provider location
- Providers can have both enabled

### Fully Implemented Features (don't re-investigate)

**Provider Job Management** - COMPLETE:
- `ProviderDashboardScreen.kt` - Stats, quick actions, booking requests with accept/reject
- `ProviderJobsScreen.kt` - Active/Completed tabs, status updates, call/navigate
- `ProviderDashboardRepository.kt` - All API calls
- Backend: `GET/POST /v1/provider/*` endpoints in `provider_dashboard.py`

**Service Image Upload** - COMPLETE:
- `UploadRepository.kt` - `uploadServiceImage()` with scaling, compression, duplicate detection
- `ServiceImagesSection.kt` - Grid UI, add button, delete, progress
- `EditServiceScreen.kt` - Full integration with image picker
- `ServiceOfferingsRepository.kt` - CRUD for images
- Backend: `POST/GET/DELETE /v1/uploads/service-image*` in `uploads.py`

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
JWT_ACCESS_EXP_MINUTES=10080  # 7 days (default in config.py)
JWT_REFRESH_EXP_MINUTES=525600  # 1 year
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
