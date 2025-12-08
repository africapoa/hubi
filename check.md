# Hubi Android App Deep Dive

## Mission & Scope
- Hubi targets the Tanzanian services marketplace with vetted providers, mobile money, and chat-ready FastAPI backend support, with this Kotlin/Compose client sitting beside the React Native app in the monorepo (`README.md:3`).
- The Android codebase is structured as a full-featured client that mirrors the marketplace UX: login, discovery, booking, provider tooling, payments, and support flows (`Hubi/app/src/main/java/com/africapoa/hubi/navigation/HubiNavHost.kt:29`).

## Architecture Snapshot
- **State + Storage:** `MainViewModel` coordinates OTP auth, discovery fetches, silent refresh, and offline location DB initialization while persisting tokens/profile data through DataStore-backed `UserPreferences` (`Hubi/app/src/main/java/com/africapoa/hubi/viewmodel/MainViewModel.kt:20`).
- **Navigation:** `HubiNavHost` wires every screen (login → discover → map/booking → profile/provider utilities) and exposes shared handlers for photos, service images, and logout events (`Hubi/app/src/main/java/com/africapoa/hubi/navigation/HubiNavHost.kt:29`).
- **Localization:** The `Lang` helper loads `swahili.json`/`english.json` at runtime, keeping keys accessible through lightweight JSON lookups (`Hubi/app/src/main/java/com/africapoa/hubi/utils/Lang.kt:20`).
- **Data access:** Modular repositories wrap the REST API for discovery, auth, booking, payments, favorites, reviews, provider dashboards, uploads, and notifications, always injecting Hubi API headers (`Hubi/app/src/main/java/com/africapoa/hubi/data/auth/AuthRepository.kt:13`, `Hubi/app/src/main/java/com/africapoa/hubi/data/booking/BookingRepository.kt:16`).
- **Device services:** Offline place lookup, MapLibre rendering, and media uploads are encapsulated in dedicated helpers (`Hubi/app/src/main/java/com/africapoa/hubi/data/location/LocationDatabase.kt:21`, `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/MapScreen.kt:95`, `Hubi/app/src/main/java/com/africapoa/hubi/media/MediaManager.kt:23`).

## What Already Works

### Authentication & Profile
- SMS OTP request/verification + refresh-token rotation go through `AuthRepository`, with the view-model storing the resulting tokens/profile in DataStore and auto-triggering OTP navigation (`Hubi/app/src/main/java/com/africapoa/hubi/data/auth/AuthRepository.kt:18`, `Hubi/app/src/main/java/com/africapoa/hubi/viewmodel/MainViewModel.kt:56`).
- The profile tab exposes language selection, profile editing, and entry points to bookings, reviews, payments, and provider mode, while `MediaManager` handles profile/cover/service image capture, crop, and uploads with auth-aware callbacks (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/ProfileScreen.kt:60`, `Hubi/app/src/main/java/com/africapoa/hubi/media/MediaManager.kt:23`).
- Provider onboarding is implemented with service category cards, location-aware business address search, and service item editors that leverage offline location data (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/ProviderRegistrationScreen.kt:60`, `Hubi/app/src/main/java/com/africapoa/hubi/ui/components/BusinessAddressField.kt:22`).

### Discovery & Customer Booking
- The Discover screen offers localized copy, pull-to-refresh, search suggestions across providers/categories/areas, filter chips, hero areas, and card actions to see providers on the map or go straight to booking (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/DiscoverScreen.kt:30`).
- Map mode uses MapLibre, live device location tracking, OpenRouteService routing, and category filters to show providers, travel estimates, and contextual booking buttons (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/MapScreen.kt:95`).
- Booking entails a rich provider card, service selection with auto price summing, Swahili copy, date/time pickers, and submission via `BookingRepository`, which also simulates confirmations offline when the API fails (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/BookProviderScreen.kt:32`, `Hubi/app/src/main/java/com/africapoa/hubi/data/booking/BookingRepository.kt:16`).
- Provider profiles, job status UI, and the (currently empty) bookings list are all wired into the nav graph, giving a cohesive customer flow even before full backend data is present (`Hubi/app/src/main/java/com/africapoa/hubi/navigation/HubiNavHost.kt:184`).

### Provider Toolkit
- `ProviderDashboardScreen` consumes stats + booking requests, exposes accept/reject actions, and routes to services/profile once the calls succeed (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/ProviderDashboardScreen.kt:1`).
- Service management lists offerings, supports edits/deletes, and opens the rich service offering editor that handles availability windows, nested service items, and photo galleries (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/MyServicesScreen.kt:1`, `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/ServiceOfferingEditor.kt:30`).
- `ServiceOfferingsRepository` and the upload APIs wrap authenticated CRUD + media uploads so provider changes propagate to the backend (`Hubi/app/src/main/java/com/africapoa/hubi/data/ServiceOfferingsRepository.kt:1`).

### Engagement, Records & Support
- Favorites, notification preferences, payment history, and reviews each have Compose screens paired with repositories and refresh states, so customers can manage trust signals and records in-app (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/FavoritesScreen.kt:17`, `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/NotificationsScreen.kt:1`, `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/PaymentsScreen.kt:1`, `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/ReviewsScreen.kt:1`).
- Help/About screens provide localized FAQs, contact info, and legal copy, ready for dialer/email deep links once those handlers are added (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/HelpScreen.kt:1`, `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/AboutScreen.kt:136`).

### Device Capabilities
- `LocationDatabase` downloads and queries a Tanzania-focused SQLite gazetteer, enabling offline-aware address suggestion and distance-aware ranking for onboarding (`Hubi/app/src/main/java/com/africapoa/hubi/data/location/LocationDatabase.kt:21`).
- `MediaManager` + `UploadRepository` streamline image capture, cropping, deduplication (MD5 hashes), and authenticated multipart uploads for profiles, covers, and service portfolios (`Hubi/app/src/main/java/com/africapoa/hubi/media/MediaManager.kt:23`, `Hubi/app/src/main/java/com/africapoa/hubi/data/upload/UploadRepository.kt:1`).
- MapLibre utilities, OpenRouteService integration, and dialer intents give immediate geographic context and communications from provider cards (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/MapScreen.kt:95`).

## Outstanding Work / Known Gaps
- `HubiNavHost` still short-circuits job status navigation because no job payload is stored/fetched by ID yet; the TODO calls for wiring `BookingRepository.fetchJobStatus` or a shared job store before pushing users onto `JobStatusScreen` (`Hubi/app/src/main/java/com/africapoa/hubi/navigation/HubiNavHost.kt:216`).
- `MyBookingsScreen` is rendered with an empty list placeholder until the bookings endpoint is plumbed in, so users cannot review active/completed jobs yet (`Hubi/app/src/main/java/com/africapoa/hubi/navigation/HubiNavHost.kt:280`).
- Provider deep-links rely on cached discovery data; the navigation TODO asks for an on-demand fetch when a provider ID is missing, otherwise back-navigation triggers immediately (`Hubi/app/src/main/java/com/africapoa/hubi/navigation/HubiNavHost.kt:184`).
- Bottom-bar actions on Discover (notifications, settings, “near me”) are stubbed out, so tapping them does nothing (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/DiscoverScreen.kt:173`).
- The provider-support screens expose phone/email buttons but the intents still need to be wired (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/HelpScreen.kt:138`, `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/AboutScreen.kt:155`).
- Job status quick actions (modify/cancel) are still TODOs, so customers cannot make follow-up changes from the status screen (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/JobStatusScreen.kt:247`).
- Service image deletion for newly picked photos is stubbed and should clear the pending URI rather than silently doing nothing (`Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/ServiceOfferingEditor.kt:742`).
- Provider dashboard’s “earnings” slot is logged but not navigated to any detail screen yet (`Hubi/app/src/main/java/com/africapoa/hubi/navigation/HubiNavHost.kt:335`).

## Nice-to-Have Feature Idea
**In-app real-time chat + proactive notifications.** The backend advertises WebSocket chat support in the monorepo readme, yet the Android app currently has only notification settings/preferences with no messaging UI (`README.md:7`, `Hubi/app/src/main/java/com/africapoa/hubi/ui/screens/NotificationsScreen.kt:1`). Implementing a Compose-based chat thread per booking (leveraging the existing `BookingConfirmation.jobId`) plus push handling would let customers and providers coordinate without leaving Hubi, reduce cancellations, and justify the “chat placeholder” promise from the product brief.
