# Hubi Enhanced Job Flow: En Route & Arrival Tracking

**Document Version:** 1.0
**Date:** December 2024
**Status:** Proposed Feature

---

## Executive Summary

This document outlines enhancements to Hubi's service booking flow to include real-time tracking of service providers traveling to customer locations. The current system jumps directly from "accepted" to "in progress," missing critical touchpoints that occur in real-world service delivery.

**Key Benefits:**
- Reduced customer anxiety during wait times
- Clear accountability for provider arrival
- Foundation for future features (navigation, transport integration)
- Improved service quality metrics and dispute resolution

---

## 1. Current State Analysis

### 1.1 Existing Job Status Flow

```
┌──────────────┐    ┌──────────────┐    ┌──────────────┐    ┌───────────────────┐    ┌──────────────┐
│  REQUESTED   │───▶│   ACCEPTED   │───▶│ IN_PROGRESS  │───▶│PROVIDER_COMPLETED │───▶│  COMPLETED   │
└──────────────┘    └──────────────┘    └──────────────┘    └───────────────────┘    └──────────────┘
     │                                                                                      │
     │                                         ┌──────────────┐                             │
     └────────────────────────────────────────▶│  CANCELLED   │◀────────────────────────────┘
                                               └──────────────┘
```

### 1.2 Current User Experience

**Customer Perspective:**
1. Submits booking request
2. Receives notification when provider accepts
3. **Gap:** No visibility on when provider will arrive
4. Provider arrives (unannounced)
5. Work begins and completes
6. Confirms completion and rates

**Provider Perspective:**
1. Receives booking request with location
2. Accepts the job
3. **Gap:** No structured way to communicate travel status
4. Travels to location (customer doesn't know)
5. Arrives and starts work
6. Completes and waits for confirmation

### 1.3 Problems with Current Flow

| Problem | Impact | Frequency |
|---------|--------|-----------|
| Customer doesn't know if provider is coming | Anxiety, repeated calls to provider | High |
| No ETA for customer planning | Customer can't prepare, time wasted | High |
| Arrival time not recorded | Disputes about punctuality | Medium |
| Provider has no navigation assistance | Delays finding location | Medium |
| No data on travel patterns | Can't optimize service areas | Low |

---

## 2. Proposed Solution

### 2.1 Two Service Delivery Models

Hubi supports two distinct service models that affect who travels:

| Model | Database Field | Who Travels | Examples |
|-------|----------------|-------------|----------|
| **Home Visit** | `accepts_home_visits = true` | Provider → Customer | Plumber, electrician, cleaner |
| **At Location** | `accepts_at_location = true` | Customer → Provider | Salon, workshop, garage |

**Important:** Some providers support both models. The booking flow should capture which model applies to each specific job.

### 2.2 Enhanced Job Status Flow

```
┌──────────────┐    ┌──────────────┐    ┌──────────────┐    ┌──────────────┐    ┌──────────────┐    ┌───────────────────┐    ┌──────────────┐
│  REQUESTED   │───▶│   ACCEPTED   │───▶│   EN_ROUTE   │───▶│   ARRIVED    │───▶│ IN_PROGRESS  │───▶│PROVIDER_COMPLETED │───▶│  COMPLETED   │
└──────────────┘    └──────────────┘    └──────────────┘    └──────────────┘    └──────────────┘    └───────────────────┘    └──────────────┘
                                              │                    │
                                              │                    │
                                    Traveler starts          Traveler arrives
                                    (provider OR customer)   (confirmed by either)
```

### 2.3 New Status Definitions

| Status | Swahili | Description |
|--------|---------|-------------|
| `EN_ROUTE` | Njiani | The traveling party has started their journey |
| `ARRIVED` | Amefika | The traveling party has arrived at the service location |

**Who triggers what:**

| Action | Home Visit (Provider travels) | At Location (Customer travels) |
|--------|------------------------------|--------------------------------|
| Mark EN_ROUTE | Provider taps "Ninaanza safari" | Customer taps "Ninaanza safari" |
| Mark ARRIVED | Provider taps "Nimefika" | Provider taps "Mteja amefika" (confirms customer arrival) |
| See ETA | Customer sees provider's ETA | Provider sees customer's ETA |
| Navigation | Provider navigates to customer | Customer navigates to provider |

### 2.4 User Experience - Home Visit Model (Provider Travels)

**Customer Perspective:**
1. Submits booking request (at their location)
2. Receives notification when provider accepts
3. **NEW:** Sees "Provider atafika ~15 dakika" when en route
4. **NEW:** Receives "Provider amefika!" notification
5. Work begins and completes
6. Confirms completion and rates

**Provider Perspective:**
1. Receives booking request with customer location
2. Accepts the job
3. **NEW:** Taps "Ninaanza safari" - can open navigation to customer
4. **NEW:** Taps "Nimefika" when at customer location
5. Taps "Anza kazi" to begin work
6. Completes and waits for confirmation

### 2.5 User Experience - At Location Model (Customer Travels)

**Customer Perspective:**
1. Submits booking request (at provider's location)
2. Receives notification when provider accepts with provider's address
3. **NEW:** Taps "Ninaanza safari" - can open navigation to provider
4. **NEW:** Provider confirms "Mteja amefika" when customer arrives
5. Work begins and completes
6. Confirms completion and rates

**Provider Perspective:**
1. Receives booking request (customer will come to them)
2. Accepts the job
3. **NEW:** Sees "Mteja anakuja ~15 dakika" when customer is en route
4. **NEW:** Taps "Mteja amefika" when customer arrives
5. Taps "Anza kazi" to begin work
6. Completes and waits for confirmation

---

## 3. Implementation Phases

### Phase 1: Basic En Route & Arrival Tracking

**Objective:** Add visibility into provider travel without external API dependencies.

#### 3.1.1 Features

| Feature | Description | Priority |
|---------|-------------|----------|
| EN_ROUTE status | Provider can mark "Ninaanza safari" | Must Have |
| ARRIVED status | Provider can mark "Nimefika" | Must Have |
| Status visibility | Customer sees current status with timestamps | Must Have |
| Push notifications | Customer notified on status changes | Must Have |
| Navigation deep link | "Fungua ramani" opens Google Maps | Should Have |
| Distance display | Show straight-line distance to customer | Should Have |

#### 3.1.2 Technical Implementation

**Database Changes:**
```sql
-- Add new columns to jobs table
ALTER TABLE jobs ADD COLUMN en_route_at TIMESTAMP NULL;
ALTER TABLE jobs ADD COLUMN arrived_at TIMESTAMP NULL;
ALTER TABLE jobs ADD COLUMN traveler_location_lat DECIMAL(10, 8) NULL;  -- Current location of whoever is traveling
ALTER TABLE jobs ADD COLUMN traveler_location_lng DECIMAL(11, 8) NULL;
ALTER TABLE jobs ADD COLUMN service_model VARCHAR(20) DEFAULT 'home_visit';  -- 'home_visit' or 'at_location'

-- service_model determines:
-- 'home_visit': provider travels to customer (default)
-- 'at_location': customer travels to provider

-- Update JobStatus enum
-- Add: 'en_route', 'arrived'
```

**Service Model Selection:**
- When booking, if provider supports both models, customer chooses
- Stored in `jobs.service_model`
- Determines who sees navigation, who marks en_route, etc.

**Backend API Changes:**

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/v1/provider/jobs/{id}/en-route` | POST | Mark job as en route, optionally include provider location |
| `/v1/provider/jobs/{id}/arrived` | POST | Mark job as arrived |
| `/v1/jobs/{id}/status` | GET | Returns current status with all timestamps |

**Status Transition Rules:**
```
ACCEPTED → EN_ROUTE (provider only)
EN_ROUTE → ARRIVED (provider only)
EN_ROUTE → CANCELLED (either party)
ARRIVED → IN_PROGRESS (provider only)
ARRIVED → CANCELLED (either party)
```

**Android App Changes:**

1. **ProviderJobsScreen.kt** - Add "Ninaanza safari" and "Nimefika" buttons
2. **MyBookingsScreen.kt** - Show enhanced status card with travel info
3. **Navigation intent** - Deep link to Google Maps
4. **Notifications** - New notification types for en_route and arrived

**UI Mockup - Provider View:**
```
┌─────────────────────────────────────┐
│  Kazi #HB000045                     │
│  Hassan Ahmed - Usafi wa nyumba     │
├─────────────────────────────────────┤
│  📍 Kimara Mwisho                   │
│  📏 5.2 km kutoka kwako             │
│  📅 Leo, 14:00                      │
├─────────────────────────────────────┤
│  ┌─────────────────────────────┐    │
│  │  🚀 Ninaanza Safari         │    │  ← Primary action
│  └─────────────────────────────┘    │
│  ┌──────────┐  ┌──────────────┐     │
│  │ 📞 Piga  │  │ 🗺️ Ramani   │     │
│  └──────────┘  └──────────────┘     │
└─────────────────────────────────────┘
```

**UI Mockup - Customer View (Home Visit - Provider En Route):**
```
┌─────────────────────────────────────┐
│  Hali ya Ombi                       │
├─────────────────────────────────────┤
│     🚗                              │
│  ━━━━━●━━━━━━━━━━━━━━○              │
│  Njiani            Wewe             │
│                                     │
│  Hassan Ahmed anakuja!              │
│  Umbali: ~5 km                      │
│  Ameanza saa 13:45                  │
├─────────────────────────────────────┤
│  ┌─────────────────────────────┐    │
│  │  📞 Piga Simu               │    │
│  └─────────────────────────────┘    │
└─────────────────────────────────────┘
```

**UI Mockup - Customer View (At Location - Customer Must Travel):**
```
┌─────────────────────────────────────┐
│  Hali ya Ombi - Salon Amina         │
├─────────────────────────────────────┤
│  ✓ Ombi limekubaliwa!               │
│                                     │
│  📍 Mahali pa huduma:               │
│  Mikocheni B, Barabara ya Ali       │
│  Hassan Mwinyi                      │
│                                     │
│  📅 Muda: Leo, 14:00                │
├─────────────────────────────────────┤
│  ┌─────────────────────────────┐    │
│  │  🚀 Ninaanza Safari         │    │  ← Customer marks en route
│  └─────────────────────────────┘    │
│  ┌──────────┐  ┌──────────────┐     │
│  │ 📞 Piga  │  │ 🗺️ Ramani   │     │  ← Navigation to provider
│  └──────────┘  └──────────────┘     │
└─────────────────────────────────────┘
```

**UI Mockup - Provider View (At Location - Waiting for Customer):**
```
┌─────────────────────────────────────┐
│  Kazi #HB000045                     │
│  Juma Bakari - Kukata nywele        │
├─────────────────────────────────────┤
│     🚗                              │
│  ━━━━━━━●━━━━━━━━━○                 │
│       Njiani      Kwako             │
│                                     │
│  Mteja anakuja!                     │
│  Umbali: ~3 km                      │
│  Ameanza saa 13:30                  │
├─────────────────────────────────────┤
│  ┌─────────────────────────────┐    │
│  │  ✓ Mteja Amefika            │    │  ← Provider confirms arrival
│  └─────────────────────────────┘    │
│  ┌──────────────────────────────┐   │
│  │  📞 Piga Simu                │   │
│  └──────────────────────────────┘   │
└─────────────────────────────────────┘
```

#### 3.1.3 Effort Estimate - Phase 1

| Component | Task | Effort |
|-----------|------|--------|
| **Database** | Add columns, migration, service_model field | 3 hours |
| **Backend** | New endpoints, status logic for both models | 8 hours |
| **Backend** | Notification messages (both models) | 3 hours |
| **Android** | Provider UI (buttons, states, both models) | 10 hours |
| **Android** | Customer UI (status display, en_route button for at_location) | 8 hours |
| **Android** | Google Maps deep link (both directions) | 2 hours |
| **Android** | Distance calculation (Haversine) | 2 hours |
| **Android** | Service model selection in booking flow | 4 hours |
| **Testing** | End-to-end flow testing (both models) | 6 hours |
| **Deployment** | Migration, release | 2 hours |
| | **Total Phase 1** | **48 hours (~6 days)** |

**Note:** Additional effort accounts for handling both service delivery models (home visit vs at location).

---

### Phase 2: ETA & Real-Time Updates

**Objective:** Provide accurate arrival time estimates using Google Routes API.

#### 3.2.1 Features

| Feature | Description | Priority |
|---------|-------------|----------|
| Accurate ETA calculation | Use Google Routes API for travel time | Must Have |
| ETA display to customer | "Atafika ~15 dakika" | Must Have |
| ETA updates | Recalculate periodically while en route | Should Have |
| Traffic consideration | Account for current traffic conditions | Should Have |
| "Almost there" notification | Alert when provider is 5 min away | Nice to Have |

#### 3.2.2 Technical Implementation

**Google Routes API Integration:**

```python
# Backend service for ETA calculation
# POST https://routes.googleapis.com/directions/v2:computeRoutes

{
  "origin": {
    "location": {
      "latLng": {"latitude": -6.7924, "longitude": 39.2083}  # Provider
    }
  },
  "destination": {
    "location": {
      "latLng": {"latitude": -6.8102, "longitude": 39.2234}  # Customer
    }
  },
  "travelMode": "DRIVE",
  "routingPreference": "TRAFFIC_AWARE"
}
```

**Response includes:**
- `duration`: Travel time in seconds
- `distanceMeters`: Distance in meters
- `polyline`: Route for display (optional)

**API Pricing (Google Routes API):**

| SKU | Price per 1,000 requests | Monthly Free Credit |
|-----|-------------------------|---------------------|
| Routes Basic | $5.00 | $200 (~40,000 requests) |
| Routes Advanced (traffic) | $10.00 | $200 (~20,000 requests) |

**Cost Projection:**
- Assume 500 jobs/month initially
- 3 ETA calculations per job (start, 2 updates)
- 1,500 requests/month = well within free tier

**Backend Changes:**

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/v1/jobs/{id}/eta` | GET | Returns current ETA if en route |
| Internal service | - | Calculates and caches ETA |

**New Database Fields:**
```sql
ALTER TABLE jobs ADD COLUMN estimated_arrival_at TIMESTAMP NULL;
ALTER TABLE jobs ADD COLUMN eta_last_updated_at TIMESTAMP NULL;
ALTER TABLE jobs ADD COLUMN route_distance_meters INTEGER NULL;
```

**ETA Update Strategy:**
1. Calculate ETA when provider starts journey
2. Recalculate every 5 minutes while en route
3. Cache results to minimize API calls
4. Update customer UI via WebSocket

**Android Changes:**
1. Display ETA on customer's job status screen
2. Show countdown timer when close
3. Background refresh of ETA every few minutes

**UI Mockup - Customer View (with ETA):**
```
┌─────────────────────────────────────┐
│  Hali ya Ombi                       │
├─────────────────────────────────────┤
│     🚗                              │
│  ━━━━━━━━●━━━━━━━━━○                │
│        Njiani      Wewe             │
│                                     │
│  Hassan Ahmed anakuja!              │
│                                     │
│  ⏱️  Atafika ~ 12 dakika            │  ← ETA from API
│  📏 Umbali: 4.8 km                  │
│                                     │
│  Imesasishwa: saa 14:03             │
├─────────────────────────────────────┤
│  ┌─────────────────────────────┐    │
│  │  📞 Piga Simu               │    │
│  └─────────────────────────────┘    │
└─────────────────────────────────────┘
```

#### 3.2.3 Effort Estimate - Phase 2

| Component | Task | Effort |
|-----------|------|--------|
| **Backend** | Google Routes API integration | 6 hours |
| **Backend** | ETA service with caching (both models) | 5 hours |
| **Backend** | Scheduled ETA updates | 4 hours |
| **Backend** | WebSocket ETA push (to correct recipient per model) | 4 hours |
| **Android** | ETA display UI (provider and customer views) | 5 hours |
| **Android** | Auto-refresh logic | 3 hours |
| **Android** | "Almost there" notification (both directions) | 3 hours |
| **Testing** | API integration tests | 4 hours |
| **Testing** | End-to-end with real routes (both models) | 6 hours |
| **DevOps** | API key setup, monitoring | 2 hours |
| | **Total Phase 2** | **42 hours (~5-6 days)** |

---

### Phase 3: Navigation & Transport (Future)

**Objective:** Help providers navigate and optionally arrange transport.

#### 3.3.1 Features

| Feature | Description | Priority |
|---------|-------------|----------|
| In-app route preview | Show route on map before starting | Should Have |
| Turn-by-turn deep link | Enhanced Google Maps integration | Should Have |
| Bolt/Uber deep links | Quick access to ride-hailing apps | Nice to Have |
| Boda-boda cost estimate | Show estimated transport cost | Nice to Have |
| Transport booking | In-app transport booking | Future |

#### 3.3.2 Technical Notes

**Google Maps Deep Link (Enhanced):**
```kotlin
// Current: Basic navigation
val uri = Uri.parse("google.navigation:q=$lat,$lng")

// Enhanced: With travel mode
val uri = Uri.parse("google.navigation:q=$lat,$lng&mode=d")  // driving
val uri = Uri.parse("google.navigation:q=$lat,$lng&mode=w")  // walking
val uri = Uri.parse("google.navigation:q=$lat,$lng&mode=b")  // bicycling
```

**Bolt Deep Link:**
```kotlin
val uri = Uri.parse("bolt://ride?pickup_lat=$providerLat&pickup_lng=$providerLng&dropoff_lat=$customerLat&dropoff_lng=$customerLng")
```

**Uber Deep Link:**
```kotlin
val uri = Uri.parse("uber://?action=setPickup&pickup[latitude]=$providerLat&pickup[longitude]=$providerLng&dropoff[latitude]=$customerLat&dropoff[longitude]=$customerLng")
```

#### 3.3.3 Effort Estimate - Phase 3

| Component | Task | Effort |
|-----------|------|--------|
| **Android** | Enhanced navigation options | 4 hours |
| **Android** | Ride-hailing deep links | 4 hours |
| **Android** | Transport cost estimation | 8 hours |
| **Backend** | Transport cost API | 6 hours |
| **Testing** | Integration with ride apps | 4 hours |
| | **Total Phase 3** | **26 hours (~3-4 days)** |

---

## 4. Combined Effort Summary

### 4.1 Phase 1 + Phase 2 (Recommended Initial Scope)

| Phase | Description | Effort | Dependencies |
|-------|-------------|--------|--------------|
| Phase 1 | Basic En Route & Arrival (both models) | 48 hours | None |
| Phase 1+ | Multi-Job UX (Smart Prioritization + Notifications) | 10 hours | Phase 1 |
| Phase 2 | ETA & Real-Time Updates | 42 hours | Phase 1, Google API key |
| **Total** | | **100 hours (~12-13 working days)** | |

### 4.2 Resource Requirements

**Development Team:**
- 1 Backend Developer (Python/FastAPI)
- 1 Android Developer (Kotlin/Compose)
- Shared: Testing & deployment

**External Services:**
- Google Cloud Platform account (for Routes API)
- Google Maps API key (already have for maps)

**Timeline with 2 developers working in parallel:**

```
Week 1:
├── Day 1-2: Database migration, backend endpoints for both models
├── Day 3-4: Android provider UI (home visit + at location models)
└── Day 5: Android customer UI, service model selection

Week 2:
├── Day 1-2: Testing Phase 1, bug fixes, deployment
├── Day 3-4: Google Routes API integration, ETA service
└── Day 5: Android ETA display, WebSocket updates

Week 3:
├── Day 1-2: End-to-end testing (both models), polish
└── Day 3: Production deployment
```

**Realistic Timeline: 2.5 - 3 weeks** (including buffer for issues)

### 4.3 Why Both Models Matter

| Model | % of Providers (Est.) | Example Services |
|-------|----------------------|------------------|
| Home Visit | ~60% | Plumbing, electrical, cleaning, repairs |
| At Location | ~30% | Salons, barbershops, workshops, garages |
| Both | ~10% | Some technicians work either way |

Not supporting the "At Location" model would leave out a significant portion of providers (salons are very common in Tanzania).

---

## 5. Success Metrics

### 5.1 Key Performance Indicators

| Metric | Current | Target | How to Measure |
|--------|---------|--------|----------------|
| Customer calls during wait | Unknown (high) | -50% | Track call button taps |
| Job cancellation rate | ~X% | -20% | Database query |
| Average provider rating | 4.1 | 4.3+ | Reviews analysis |
| Time from accept to arrival | Unknown | Tracked | New timestamps |
| Customer satisfaction | Unknown | Baseline + survey | In-app feedback |

### 5.2 Data Collection

New data points to track:
- Time between ACCEPTED → EN_ROUTE (provider preparation time)
- Time between EN_ROUTE → ARRIVED (actual travel time)
- ETA accuracy (estimated vs actual arrival)
- Navigation usage (how often providers open maps)

---

## 6. Risks & Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Google API costs exceed free tier | Low | Medium | Monitor usage, implement caching |
| Providers don't use new statuses | Medium | High | In-app education, make it easy |
| GPS accuracy issues | Medium | Low | Use last known location, manual override |
| Customer location incorrect | Medium | Medium | Allow location correction |
| Network issues during travel | Medium | Low | Offline queue, sync when online |

---

## 7. Multi-Job Management UX

### 7.1 The Challenge

Providers often handle multiple jobs concurrently, each in different stages:

**Example Scenario - Mobile Provider (Fundi):**
```
09:00 - En route to Customer A (electrical repair)
09:45 - Working at Customer A
10:30 - Customer B's appointment starts (must leave A)
11:00 - En route to Customer B
11:30 - Working at Customer B
12:00 - Customer C confirms booking for 14:00
```

**Example Scenario - Fixed Location (Salon):**
```
10:00 - Customer A arrives (haircut - 30 min)
10:15 - Customer B arrives early (braiding - 2 hours, different stylist)
10:30 - Customer C en route (pedicure - 45 min)
10:45 - Customer A done, Customer D arrives
```

**Current UX Problem:**
- Provider opens app, sees list of 5 jobs
- Has to scroll and tap each to see status
- No clear "what should I do next?"
- Easy to miss that Customer C is arriving

### 7.2 Proposed Solutions

#### Solution A: Smart Job Prioritization (Recommended)

Jobs automatically sorted by urgency:

```
┌─────────────────────────────────────┐
│  Kazi Zangu                    ⚙️   │
├─────────────────────────────────────┤
│  🔴 SASA HIVI (Action Needed)       │
├─────────────────────────────────────┤
│  ┌─────────────────────────────────┐│
│  │ 🚗 Juma - Njiani kwako          ││  ← Customer arriving (at_location)
│  │    Atafika ~ 5 dakika           ││
│  │    [✓ Amefika]                  ││
│  └─────────────────────────────────┘│
│  ┌─────────────────────────────────┐│
│  │ ⏱️ Sarah - Inasubiri kuanza     ││  ← Accepted, time to start
│  │    Imepangwa: 10:00 (sasa!)     ││
│  │    [🚀 Anza Safari]             ││
│  └─────────────────────────────────┘│
├─────────────────────────────────────┤
│  🟡 INAKUJA (Coming Up)             │
├─────────────────────────────────────┤
│  │ Hassan - Usafi wa nyumba        ││
│  │ Imepangwa: 14:00 (saa 4)        ││
├─────────────────────────────────────┤
│  🟢 KAZINI (In Progress)            │
├─────────────────────────────────────┤
│  │ Amina - Kukata nywele           ││  ← Currently working
│  │ Imeanza: 09:30 (dakika 45)      ││
│  │ [✓ Kazi Imekwisha]              ││
└─────────────────────────────────────┘
```

**Priority Logic:**
1. 🔴 **SASA HIVI** - Needs immediate action
   - Customer en route (will arrive soon)
   - Scheduled time is now or past
   - Provider marked arrived but hasn't started

2. 🟢 **KAZINI** - Currently working
   - Status = IN_PROGRESS
   - Show elapsed time

3. 🟡 **INAKUJA** - Upcoming
   - Scheduled within next 2 hours
   - Sorted by scheduled time

#### Solution B: Active Job Focus Mode

When provider is en route or working, show a focused view:

```
┌─────────────────────────────────────┐
│  ← Kazi Yangu ya Sasa               │
├─────────────────────────────────────┤
│                                     │
│        🚗 NJIANI                    │
│                                     │
│     Sarah Bakari                    │
│     Usafi wa nyumba                 │
│                                     │
│     📍 Mikocheni B                  │
│     ⏱️ Atafika ~ 8 dakika           │
│                                     │
│  ┌─────────────────────────────────┐│
│  │  🗺️ Fungua Ramani               ││
│  └─────────────────────────────────┘│
│  ┌─────────────────────────────────┐│
│  │  ✓ Nimefika                     ││
│  └─────────────────────────────────┘│
│                                     │
├─────────────────────────────────────┤
│  📋 Kazi nyingine: 3                │  ← Tap to see other jobs
│  🔔 Juma anakuja (5 dk)             │  ← Alert about next arrival
└─────────────────────────────────────┘
```

**Features:**
- Large, clear status display
- Primary actions prominent
- Other jobs collapsed but accessible
- Alerts for urgent items

#### Solution C: Notification-Driven Actions

Deep-link notifications that take provider directly to action:

```
┌─────────────────────────────────────┐
│ 🔔 Hubi                        sasa │
│ Mteja anakuja!                      │
│ Juma atafika ~ 5 dakika             │
│ [Angalia] [Amefika ✓]               │  ← Quick action buttons
└─────────────────────────────────────┘
```

**Notification Types with Quick Actions:**

| Event | Quick Actions |
|-------|--------------|
| Customer en route | "Angalia", "Amefika" |
| Scheduled time approaching | "Anza Safari", "Badilisha muda" |
| Customer arrived | "Anza Kazi", "Piga simu" |
| Job running long | "Kazi imekwisha", "Muda zaidi" |

#### Solution D: Timeline View (For Day Planning)

Visual timeline of the day's jobs:

```
┌─────────────────────────────────────┐
│  Leo, Desemba 8                     │
├─────────────────────────────────────┤
│                                     │
│  09:00 ━━━●━━━━━━━━━━ Amina         │  ← Completed
│          │ ✓ Kukata nywele          │
│  10:00 ━━┿━━●━━━━━━━━ Sarah         │  ← In progress (now)
│          │  │ 🔧 Usafi nyumba       │
│  11:00 ━━┿━━┿━━━━━━━━               │
│          │  │                       │
│  12:00 ━━┿━━┿━━━━━━━━               │
│          │  │                       │
│  13:00 ━━┿━━┿━━━━━━━━               │
│          │  │                       │
│  14:00 ━━┿━━┿━━○━━━━━ Hassan        │  ← Scheduled
│             │   Marekebisho         │
│  15:00 ━━━━━┿━━━━━━━━               │
│                                     │
└─────────────────────────────────────┘
```

### 7.3 Recommended Approach

**Phase 1 (with En Route feature):**
- Implement **Solution A** (Smart Prioritization)
- Add **Solution C** (Notification Quick Actions)
- Simple, low additional effort

**Phase 2 (later):**
- Add **Solution B** (Focus Mode) as optional view
- Consider **Solution D** (Timeline) for power users

### 7.4 Implementation Effort

| Solution | Effort | Value | Priority |
|----------|--------|-------|----------|
| Smart Prioritization | 6 hours | High | Phase 1 |
| Notification Quick Actions | 4 hours | High | Phase 1 |
| Focus Mode | 8 hours | Medium | Phase 2 |
| Timeline View | 12 hours | Medium | Future |

**Updated Phase 1 Total:** 48 + 10 = **58 hours (~7-8 days)**

### 7.5 Fixed Location (Salon) Specific Considerations

For providers who operate at a fixed location with walk-ins and appointments:

**Queue Management Features:**
- "Wanasubiri" (Waiting) count display
- Estimated wait time for each customer
- "Mwingine" (Next) button to move queue
- Walk-in vs Appointment distinction

```
┌─────────────────────────────────────┐
│  Wateja wa Leo          3 wanasubiri│
├─────────────────────────────────────┤
│  🟢 KAZINI SASA                     │
│  │ Amina - Braiding (1:30 imebaki) ││
├─────────────────────────────────────┤
│  ⏳ WANASUBIRI                       │
│  1. Juma - Kukata (amefika 10:15)  ││
│  2. Sarah - Pedicure (imepangwa 11)││
│  3. Hassan - Walk-in (amefika 10:30)│
├─────────────────────────────────────┤
│  [+ Mteja Mpya]                     │
└─────────────────────────────────────┘
```

This is essentially **queue/appointment management** - potentially a larger feature that could be its own phase.

---

## 8. Future Considerations

### 7.1 Live Location Tracking (Not in Current Scope)

Real-time provider location on map would require:
- Background location service on provider's phone
- WebSocket streaming of location updates
- Battery optimization considerations
- Privacy controls

**Recommendation:** Defer to later phase due to complexity and privacy concerns.

### 7.2 Multi-Provider Dispatch

For future marketplace features:
- Show multiple available providers to customer
- Track who's closest and fastest
- Auto-assignment based on ETA

### 7.3 Analytics Dashboard

Provider performance metrics:
- Average travel time
- On-time arrival rate
- Service area heat maps
- Optimal scheduling recommendations

---

## 8. Appendix

### 8.1 API Endpoint Specifications

**POST /v1/provider/jobs/{job_id}/en-route**

Request:
```json
{
  "provider_lat": -6.7924,
  "provider_lng": 39.2083
}
```

Response:
```json
{
  "success": true,
  "message": "Safari imeanza",
  "job_id": 45,
  "new_status": "en_route",
  "estimated_arrival_minutes": 15,
  "distance_km": 5.2
}
```

**POST /v1/provider/jobs/{job_id}/arrived**

Response:
```json
{
  "success": true,
  "message": "Umefika - anza kazi",
  "job_id": 45,
  "new_status": "arrived"
}
```

**GET /v1/jobs/{job_id}/tracking**

Response:
```json
{
  "job_id": 45,
  "status": "en_route",
  "provider_name": "Hassan Ahmed",
  "en_route_at": "2024-12-08T14:45:00Z",
  "estimated_arrival_at": "2024-12-08T15:00:00Z",
  "estimated_minutes_remaining": 12,
  "distance_km": 4.8,
  "customer_location": {
    "lat": -6.8102,
    "lng": 39.2234,
    "address": "Kimara Mwisho"
  }
}
```

### 8.2 Notification Messages (Swahili)

**Home Visit Model (Provider travels to Customer):**

| Event | Recipient | Title | Body |
|-------|-----------|-------|------|
| Provider starts journey | Customer | Mtoa huduma anakuja! 🚗 | {provider_name} ameanza safari - atafika ~ {eta} dakika |
| Provider almost there | Customer | Karibu kufika! | {provider_name} yuko dakika 5 kutoka kwako |
| Provider arrived | Customer | Amefika! ✓ | {provider_name} amefika - kazi inaanza |

**At Location Model (Customer travels to Provider):**

| Event | Recipient | Title | Body |
|-------|-----------|-------|------|
| Customer starts journey | Provider | Mteja anakuja! 🚗 | {customer_name} ameanza safari - atafika ~ {eta} dakika |
| Customer almost there | Provider | Mteja karibu kufika! | {customer_name} yuko dakika 5 kutoka kwako |
| Customer arrived | Customer | Umefika! ✓ | Karibu! {provider_name} anakusubiri. Kazi inaanza. |
| Booking accepted (with address) | Customer | Ombi Limekubaliwa! ✓ | {provider_name} amekubali. Mahali: {provider_address} |

### 8.3 State Machine Diagram

```
                    ┌─────────────────────────────────────────────────────────┐
                    │                                                         │
                    ▼                                                         │
┌──────────┐   ┌──────────┐   ┌──────────┐   ┌──────────┐   ┌──────────┐   ┌──────────┐
│REQUESTED │──▶│ ACCEPTED │──▶│ EN_ROUTE │──▶│ ARRIVED  │──▶│IN_PROGRESS──▶│PROV_COMP │──▶ COMPLETED
└──────────┘   └──────────┘   └──────────┘   └──────────┘   └──────────┘   └──────────┘
     │              │              │              │              │              │
     │              │              │              │              │              │
     └──────────────┴──────────────┴──────────────┴──────────────┴──────────────┘
                                          │
                                          ▼
                                    ┌──────────┐
                                    │CANCELLED │
                                    └──────────┘
```

---

**Document Prepared By:** Claude (AI Assistant)
**For Review By:** Hubi Partners & Development Team

---

*This document is version-controlled and will be updated as implementation progresses.*
