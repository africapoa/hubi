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
- **My Bookings** - List of user's jobs with status (Maombi Yangu)
- **Provider Registration** - Multi-step form with service offerings
- **Service Management** - MyServicesScreen for providers to view/delete services
- **Profile** - Photo upload, cover photo (edge-to-edge), edit profile, full-screen image viewer
- **Push Notifications** - FCM with SMS fallback after 3 minutes
- **Deep Links** - `/j/{jobId}` for jobs, `/p/{providerId}` for providers
- **Provider Dashboard** - Stats (earnings, active jobs, rating, completed jobs), quick actions
- **Provider Job Management** - Accept/reject requests, view jobs by status, update status (in_progress→completed), call/navigate to customer
- **Service Image Upload** - Upload portfolio images for services (with scaling, compression, duplicate detection), grid display, delete
- **Portfolio Gallery** - Service images displayed on ProviderProfileScreen with full-screen viewer
- **Real-time Updates (WebSocket)** - Job status changes sync instantly between customer and provider devices

### Recent Changes (2025-12-08)

#### Portfolio Images on ProviderProfileScreen (COMPLETE)
- **Feature:** Display service portfolio images to customers viewing provider profile
- **Changes:**
  - `backend/app/services/discovery.py` - Returns full URLs for service images
  - `ui/screens/ProviderProfileScreen.kt` - Added "Picha za Kazi" section with horizontal scroll gallery
  - Full-screen image viewer on tap

#### Real-time WebSocket Updates (COMPLETE)
- **Feature:** Job status changes update instantly without manual refresh
- **Architecture:** WebSocket + Redis pub/sub for scaling
- **Backend changes:**
  - `app/services/websocket/` - New WebSocket manager with Redis pub/sub
  - `app/services/websocket/manager.py` - ConnectionManager, sync/async publish functions
  - `app/services/websocket/events.py` - WebSocketEvent, EventType enum
  - `app/api/v1/websocket.py` - WebSocket endpoint at `/v1/ws`
  - `app/services/notifications/job_notifications.py` - Sends WebSocket events on status change
  - `app/main.py` - Lifespan handler starts/stops pub/sub listener
  - `requirements.txt` - Added `websockets==12.0`
- **Android changes:**
  - `services/WebSocketService.kt` - OkHttp WebSocket client with auto-reconnect
  - `MainActivity.kt` - WebSocket lifecycle (connect on foreground, disconnect on background)
  - `ui/screens/JobStatusScreen.kt` - Listens to WebSocket events, auto-refreshes on status change
  - `ui/screens/ProviderDashboardScreen.kt` - Listens to WebSocket events for new bookings
- **Nginx config:** Updated `/v1/ws` location for WebSocket proxy

#### Consistent public_id Usage (COMPLETE)
- **Problem:** Multiple job ID formats caused WebSocket matching failures
- **Solution:** Android app now uses `public_id` consistently for job identification
- **Changes:**
  - `data/booking/BookingRepository.kt` - Uses `public_id` instead of formatted `job_id`
  - `ui/screens/JobStatusScreen.kt` - Simplified WebSocket event matching

#### Server Stability Improvements
- **Problem:** Production server (957MB RAM) was freezing due to memory pressure
- **Solution:** Added 8GB swap file for safety buffer
- **Root cause:** No swap + WebSocket/Redis connections caused memory spikes

---

## Next Steps

### 1. Payment Integration (see `payment.md`)
- Decide payment method support (Cash, M-Pesa, Tigo Pesa)
- Decide payment timing (completion vs advance)
- Commission collection strategy
- Mobile money API integration

### 2. Commit and Clean Up
- Commit all WebSocket and portfolio image changes
- Clean up any debug logging

### 3. UI Polish
- Review and polish booking flow screens
- Improve job status display in My Bookings
- Better loading/error states

### 4. Engagement Features (from engagement_playbook.md)
- **In-App Chat** - Chat thread per booking for customer↔provider coordination (WebSocket infrastructure ready)
- **Activity Feed** - "What's Happening on Hubi" showing recent marketplace events
- **Conversion Nudges** - Limited-time offers, badges, testimonials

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
- `data/DiscoveryRepository.kt` - Provider discovery with images
- `ui/screens/JobStatusScreen.kt` - Job status with WebSocket auto-refresh
- `ui/screens/ProviderDashboardScreen.kt` - Provider dashboard with WebSocket events

### Backend
- `app/api/v1/jobs.py` - Job CRUD endpoints
- `app/api/v1/websocket.py` - WebSocket endpoint
- `app/services/websocket/manager.py` - WebSocket connection manager with Redis pub/sub
- `app/services/notifications/job_notifications.py` - Push + WebSocket notifications
- `app/services/discovery.py` - Provider search with images

---

## Test Accounts
- **Phone 1:** +255754021728 (Hassan Ahmed) - Provider
- **Phone 2:** Customer account
- **Two-device setup:** Both connected via `adb tcpip` on ports 5555/5566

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
