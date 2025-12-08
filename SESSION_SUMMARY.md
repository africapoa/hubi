# Hubi App - Current Status
**Last Updated:** 2025-12-08
**Branch:** refactoring
**API:** Production (`https://hubi.africapoa.com`)

---

## Current State

### Working Features
- **Authentication** - OTP login, 7-day access tokens with auto-refresh on 401, 1-year refresh tokens
- **Provider Discovery** - Search, category filters, map view with markers
- **Booking Flow** - Select provider → choose services → set date/time → confirm → job created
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

### Recent Changes (2025-12-08)

#### Client Confirmation Flow (COMPLETE)
- **Feature:** Provider marks job as "provider_completed", customer must confirm and rate
- **Backend changes:**
  - Added `PROVIDER_COMPLETED` status to job flow
  - New endpoint `POST /v1/jobs/{public_id}/confirm` for client confirmation with rating
  - `job_notifications.py` - Notifications for provider_completed and client_confirmed events
- **Android changes:**
  - `MyBookingsScreen.kt` - Shows "Thibitisha na Ukadirie" button for provider_completed jobs
  - Rating dialog with 1-5 stars and optional comment
  - Job status updates via WebSocket when provider marks complete

#### Moved Requests to "Kazi Zangu" (COMPLETE)
- **Feature:** Booking requests now appear in ProviderJobsScreen instead of separate Dashboard section
- **Changes:**
  - `ProviderDashboardScreen.kt` - Removed "Maombi Yanayosubiri" section
  - `ProviderJobsScreen.kt` - Added requests at top of job list with accept/reject buttons
  - Requests ordered by most recent, appear above active jobs

#### Badge on "Kazi Zangu" Button (COMPLETE)
- **Feature:** Red badge showing pending request count on Dashboard's "Kazi Zangu" button
- **Changes:**
  - `ProviderDashboardScreen.kt` - Added `pendingRequestsCount` state and badge to QuickActionButton
  - Badge shows count of jobs with status="requested"

#### Backend Fix for "all" Status Filter (COMPLETE)
- **Problem:** `GET /v1/provider/jobs?status=all` wasn't returning "requested" status jobs
- **Solution:** Fixed filter logic in `provider_dashboard.py` to include all statuses when `status="all"`

#### Enhanced Job Flow Documentation (NEW)
- **Document:** `docs/enhanced-job-flow.md` - Comprehensive plan for en route & arrival tracking
- **Features planned:**
  - EN_ROUTE and ARRIVED statuses
  - Support for both service models (provider travels vs customer travels)
  - ETA calculation via Google Routes API
  - Multi-job management UX with smart prioritization
  - Notification quick actions
- **Effort estimate:** ~100 hours (12-13 days) for Phase 1 + Phase 2
- **Timeline:** ~3 weeks with 2 developers

---

## Tomorrow's Work (2025-12-09)

### Start Implementing Enhanced Job Flow
See `docs/enhanced-job-flow.md` for full plan.

**Phase 1 Tasks:**
1. Database migration - Add `en_route_at`, `arrived_at`, `service_model` columns
2. Backend endpoints - `/v1/provider/jobs/{id}/en-route`, `/v1/provider/jobs/{id}/arrived`
3. Android provider UI - "Ninaanza safari" and "Nimefika" buttons
4. Android customer UI - Status display showing provider en route
5. Google Maps deep link for navigation
6. Notification messages for both service models

**Key Considerations:**
- Two service models: "home_visit" (provider travels) vs "at_location" (customer travels)
- Multi-job UX: Smart prioritization for providers with concurrent jobs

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
# Build & install Android app
cd Hubi && ./gradlew :app:assembleDebug && adb install -r app/build/outputs/apk/debug/app-debug.apk

# Start app
adb shell am start -n com.africapoa.hubi/.MainActivity

# Screenshot
adb exec-out screencap -p > /home/n2/Desktop/hubi/design/screenshot.png

# View logs
adb logcat | grep -E "HTTP|Auth|Booking|WebSocket"

# Deploy backend to production
cd backend && docker build -t ghcr.io/africapoa/hubi-backend:latest . && docker push ghcr.io/africapoa/hubi-backend:latest
ssh oracle "cd .africapoa/web && docker compose pull hubi-backend && docker compose up -d hubi-backend"

# Production database
ssh oracle "docker exec hubi-postgres psql -U hubi_dev -d hubi_dev"

# Local backend
make dev  # Start
make stop # Stop
docker logs hubi-backend --tail 50

# Two-device testing
adb devices -l
adb -s 192.168.100.4:5566 logcat | grep WebSocket  # Phone 1
adb -s 192.168.100.5:5555 logcat | grep WebSocket  # Phone 2
```

---

## Key Files

### Android
- `MainActivity.kt` - Navigation, token sync, WebSocket lifecycle
- `services/WebSocketService.kt` - WebSocket client with auto-reconnect
- `utils/IOUtils.kt` - HTTP with auto-refresh on 401
- `ui/components/Atoms.kt` - Avatar, AvatarPlaceholder, reusable components
- `data/booking/BookingRepository.kt` - Job creation and fetching (uses public_id)
- `ui/screens/ProviderJobsScreen.kt` - Provider's jobs + requests with accept/reject
- `ui/screens/ProviderDashboardScreen.kt` - Provider dashboard with badge on Kazi Zangu
- `ui/screens/MyBookingsScreen.kt` - Customer bookings with confirmation flow

### Backend
- `app/api/v1/jobs.py` - Job CRUD endpoints, client confirmation
- `app/api/v1/provider_dashboard.py` - Provider stats, booking requests, job management
- `app/api/v1/websocket.py` - WebSocket endpoint
- `app/services/websocket/manager.py` - WebSocket connection manager with Redis pub/sub
- `app/services/notifications/job_notifications.py` - Push + WebSocket notifications

### Documentation
- `docs/enhanced-job-flow.md` - En route & arrival tracking plan (START HERE TOMORROW)
- `payment.md` - Payment integration planning

---

## Test Accounts
- **Phone 1:** +255754021728 (Hassan Ahmed) - Provider
- **Phone 2:** Customer account
- **Two-device setup:** Both connected via `adb tcpip` on ports 5555/5566

---

## Job Status Flow

```
REQUESTED → ACCEPTED → IN_PROGRESS → PROVIDER_COMPLETED → COMPLETED
                                            ↑                  ↑
                                     Provider marks      Customer confirms
                                      "Kazi imekwisha"    + rates

Future (from enhanced-job-flow.md):
REQUESTED → ACCEPTED → EN_ROUTE → ARRIVED → IN_PROGRESS → PROVIDER_COMPLETED → COMPLETED
```

---

## Architecture Notes

### WebSocket Flow
```
Provider changes job status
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
