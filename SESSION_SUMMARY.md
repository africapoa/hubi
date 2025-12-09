# Hubi App - Current Status
**Last Updated:** 2025-12-09
**Branch:** refactoring
**API:** Production (`https://hubi.africapoa.com`)

---

## Current State

### Working Features
- **Authentication** - OTP login, 7-day access tokens with auto-refresh on 401, 1-year refresh tokens
- **Provider Discovery** - Search, category filters, map view with markers
- **Booking Flow** - Select provider → choose services → select service model → set date/time → confirm → job created
- **Service Model Selection** - Customer can choose "Nyumbani kwangu" (home visit) or "Kwenda kwake" (at location) when booking providers that support both
- **My Bookings** - List of user's jobs with status, client confirmation flow with rating
- **Provider Registration** - Multi-step form with service offerings
- **Service Management** - MyServicesScreen for providers to view/delete services
- **Profile** - Photo upload, cover photo (edge-to-edge), edit profile, full-screen image viewer
- **Push Notifications** - FCM with SMS fallback after 3 minutes
- **Deep Links** - `/j/{jobId}` for jobs, `/p/{providerId}` for providers
- **Provider Dashboard** - Stats, quick actions with badge on "Kazi Zangu" for pending requests
- **Provider Job Management** - Accept/reject requests in "Kazi Zangu", view jobs by status, update status, call/navigate
- **Service Image Upload** - Upload portfolio images for services, grid display, delete
- **Portfolio Gallery** - Service images displayed on ProviderProfileScreen with full-screen viewer
- **Real-time Updates (WebSocket)** - Job status changes sync instantly between customer and provider devices
- **Client Confirmation** - Customer confirms job completion and rates provider before job is marked complete
- **Optimistic Updates** - Client job confirmation updates UI immediately without waiting for API

### Recent Changes (2025-12-09)

#### Phase 1 Enhanced Job Flow (COMPLETE)

##### Service Model Support (COMPLETE)
- **Backend:**
  - Added `service_model` field to `JobCreate` schema (jobs.py)
  - Updated `job_to_schema()` to return `service_model` in API responses
  - Jobs table already has `service_model` column from earlier migration

- **Android:**
  - Added `serviceModel` to `BookingListItem`, `BookingConfirmation`, and DTOs
  - `BookProviderScreen.kt` - Service model selection UI (radio buttons with icons)
    - Only shows when provider supports both `acceptsHomeVisits` AND `acceptsAtLocation`
    - Options: "Nyumbani kwangu" (home visit) / "Kwenda kwake" (at location)
  - Localization strings added to `swahili.json` and `english.json`

##### EN_ROUTE/ARRIVED Status Transitions (COMPLETE)
- **Backend (`jobs.py`):**
  - Added EN_ROUTE and ARRIVED to valid state transitions
  - Logic to determine who can trigger transitions based on service_model:
    - `home_visit`: Provider marks EN_ROUTE (they travel to customer)
    - `at_location`: Customer marks EN_ROUTE (they travel to provider)
    - Both: Provider confirms ARRIVED
  - Timestamps: `en_route_at`, `arrived_at` saved when status changes

- **Android:**
  - `BookingRepository.kt` - Added `updateJobStatus()` function for PATCH requests
  - `JobStatusScreen.kt`:
    - Timeline steps now show different text based on service model
    - For `at_location`: Shows customer perspective ("Uko njiani" instead of "Ameanza kuja")
    - Added "Ninaanza safari" button for customer in ACCEPTED step (at_location jobs only)
    - Button triggers `updateJobStatus(EN_ROUTE)` API call

##### At-Location Job Flow (COMPLETE)
- **Backend (`jobs.py`):**
  - WebSocket notifications sent for EN_ROUTE/ARRIVED/IN_PROGRESS status changes
  - Customer can mark ARRIVED for at_location jobs (both customer and provider can trigger)
  - Added `customer_en_route` and `customer_arrived` notification messages

- **Android (Provider Side - `ProviderJobDetailScreen.kt`):**
  - Service-model-aware timeline UI
  - For at_location ACCEPTED: Shows "Subiri mteja aanze safari" (no button - customer initiates)
  - For at_location EN_ROUTE: Shows "Mteja yuko njiani" with "Mteja Amefika" button
  - Stage label changed from "Imekubaliwa" to "Umekubali" (active voice for provider)

- **Android (Customer Side - `JobStatusScreen.kt`):**
  - Auto-expands ACCEPTED step for at_location jobs (makes button visible immediately)
  - Added "Nimefika" button for customer in EN_ROUTE step (at_location jobs)
  - ARRIVED step title shows "Amefika" instead of "Umefika"
  - Payment confirmation uses optimistic update (no page reload)

##### Bug Fixes
- Fixed MyBookingsScreen filter missing EN_ROUTE, ARRIVED, CLIENT_CONFIRMED statuses
- Fixed CLIENT_CONFIRMED label from "Malipo" to "Umethitibisha"
- Fixed WebSocket event sending wrong status in `notify_client_confirmed`
- Fixed ProviderDashboardScreen to listen for JOB_STATUS_CHANGED events (not just JOB_CREATED)
- Implemented optimistic updates for client job confirmation
- Removed unnecessary toasts (kept only for errors)
- Fixed provider side showing wrong button text for at_location jobs

##### Provider Configuration
- Hassan Ahmed (user_id=3) now supports both service models:
  - `accepts_home_visits = true`
  - `accepts_at_location = true`

#### Context Management Guidelines (Added to CLAUDE.md)
- File reads: Use `limit: 50-100` lines, use `offset` for specific sections
- Grep: Use `-C 2` or `-C 3` context, not `-C 10`. Use `files_with_matches` first
- Logs: Tight filters on `adb logcat`, small `tail` values
- Exploration: Use `Task` tool with `subagent_type=Explore` for multi-step searches

---

## Job Status Flow

```
Current Flow:
REQUESTED → ACCEPTED → EN_ROUTE → ARRIVED → IN_PROGRESS → PROVIDER_COMPLETED → CLIENT_CONFIRMED → COMPLETED
                ↑          ↑
         Provider/Customer  Provider confirms
         starts journey     arrival

Service Model determines who triggers EN_ROUTE:
- home_visit: Provider marks EN_ROUTE (they travel)
- at_location: Customer marks EN_ROUTE (they travel)
```

---

## Pending Tasks

### Payment Integration
- Integrate Selcom for Mobile Money payments
- Implement cash flow with platform fee collection
- See `payment.md` for details

### UI Polish
- Review and polish booking flow screens
- Better loading/error states

---

## Quick Commands

```bash
# Build & install Android app (both devices)
cd Hubi && ./gradlew :app:assembleDebug && \
  adb -s 192.168.100.4:5566 install -r app/build/outputs/apk/debug/app-debug.apk && \
  adb -s 192.168.100.5:5555 install -r app/build/outputs/apk/debug/app-debug.apk

# Start app
adb shell am start -n com.africapoa.hubi/.MainActivity

# Screenshot
adb exec-out screencap -p > /home/n2/Desktop/hubi/design/screenshot.png

# View logs
adb logcat | grep -E "HTTP|Auth|Booking|WebSocket|JobStatus"

# Deploy backend to production
cd backend && docker build -t ghcr.io/africapoa/hubi-backend:latest . && docker push ghcr.io/africapoa/hubi-backend:latest
ssh oracle "cd .africapoa/web && docker compose pull hubi-backend && docker compose up -d hubi-backend"

# Production database
ssh oracle "docker exec -e PGPASSWORD=hubi_dev hubi-postgres psql -U hubi_dev -d hubi_dev"

# Check recent jobs
ssh oracle "docker exec -e PGPASSWORD=hubi_dev hubi-postgres psql -U hubi_dev -d hubi_dev -c 'SELECT id, service_model, status FROM jobs ORDER BY id DESC LIMIT 5;'"

# Local backend
make dev  # Start
make stop # Stop
docker logs hubi-backend --tail 50

# Two-device testing
adb devices -l
adb -s 192.168.100.4:5566 logcat | grep WebSocket  # Customer phone
adb -s 192.168.100.5:5555 logcat | grep WebSocket  # Provider phone (Hassan Ahmed)
```

---

## Key Files

### Android
- `MainActivity.kt` - Navigation, token sync, WebSocket lifecycle
- `services/WebSocketService.kt` - WebSocket client with auto-reconnect
- `utils/IOUtils.kt` - HTTP with auto-refresh on 401
- `ui/components/Atoms.kt` - Avatar, AvatarPlaceholder, reusable components
- `data/booking/BookingRepository.kt` - Job creation, fetching, status updates
- `ui/screens/BookProviderScreen.kt` - Booking form with service model selection
- `ui/screens/JobStatusScreen.kt` - Timeline view with service-model-aware UI
- `ui/screens/ProviderJobsScreen.kt` - Provider's jobs + requests with accept/reject
- `ui/screens/ProviderDashboardScreen.kt` - Provider dashboard with badge on Kazi Zangu
- `ui/screens/MyBookingsScreen.kt` - Customer bookings with confirmation flow

### Backend
- `app/api/v1/jobs.py` - Job CRUD, status transitions, client confirmation
- `app/api/v1/provider_dashboard.py` - Provider stats, booking requests, job management
- `app/api/v1/websocket.py` - WebSocket endpoint
- `app/services/websocket/manager.py` - WebSocket connection manager with Redis pub/sub
- `app/services/notifications/job_notifications.py` - Push + WebSocket notifications
- `app/schemas/job.py` - Job schemas including service_model

### Documentation
- `docs/enhanced-job-flow.md` - En route & arrival tracking plan
- `payment.md` - Payment integration planning

---

## Test Accounts
- **Phone 5555:** +255754021728 (Hassan Ahmed) - Provider (supports both service models)
- **Phone 5566:** Customer account
- **Two-device setup:** Both connected via `adb tcpip` on ports 5555/5566

---

## Architecture Notes

### WebSocket Flow
```
Provider/Customer changes job status
    ↓
notify_job_status_change() called
    ↓
publish_event_sync() publishes to Redis channel
    ↓
ConnectionManager's pub/sub listener receives event
    ↓
Routes to connected WebSocket clients by user_id
    ↓
Android WebSocketService receives message
    ↓
JobStatusScreen/ProviderDashboard auto-refreshes
```

### Job ID Types
| Field | Format | Usage |
|-------|--------|-------|
| `id` | `12` | Database primary key |
| `public_id` | `g2uUrrUdb7` | **Primary identifier** - WebSocket, URLs, API calls |
| `job_id` | `HB000012` | Display only (human-readable for support calls) |

### Service Models
| Model | Database Field | Who Travels | EN_ROUTE triggered by |
|-------|----------------|-------------|----------------------|
| Home Visit | `service_model = 'home_visit'` | Provider → Customer | Provider |
| At Location | `service_model = 'at_location'` | Customer → Provider | Customer |
