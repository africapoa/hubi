# Hubi Marketplace Monorepo

Hubi is a Tanzania-focused local services marketplace that connects customers with vetted providers. This repository houses the FastAPI backend, React Native mobile app, and shared infrastructure required to run the platform end-to-end.

## Stack Overview
- **Frontend:** React Native (Expo-ready), TypeScript, React Query, Zustand, React Navigation, react-hook-form + zod
- **Backend:** FastAPI, SQLAlchemy, PostgreSQL, Redis, Celery, JWT auth, WebSocket chat
- **Payments:** Mobile money abstraction (Vodacom M-Pesa, Tigo Pesa, Airtel Money) with mock provider + webhook verification
- **Infra:** Docker Compose for local dev, Terraform + Dockerfiles for prod, Nginx reverse proxy, GitHub Actions CI

## Repository Layout
```
.
├── backend/          # FastAPI app, models, services, Celery tasks, tests
├── mobile/           # React Native app (Expo-friendly) with i18n + chat
├── android/          # Native Android Compose app (Kotlin, Retrofit, DataStore)
├── infra/
│   ├── docker-compose.yml
│   └── nginx/
├── README.md
├── Makefile
└── .gitignore
```

## Getting Started
1. Set up the backend virtual environment (we keep ours in `~/.python-environments/hubi`):
   ```bash
   python -m venv ~/.python-environments/hubi
   source ~/.python-environments/hubi/bin/activate
   pip install -r backend/requirements.txt
   ```
2. Copy environment templates:
   ```bash
   cp backend/.env.example backend/.env
   cp mobile/.env.example mobile/.env
   cp infra/.env.example infra/.env
   ```
   - To enable Google one-tap signup, fill in `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` in `backend/.env`, and provide the Expo/Android/iOS client IDs under `mobile/app.json` → `extra`.
3. Start the full stack:
   ```bash
   make dev
   ```
4. Apply database migrations (run this anytime models change):
   ```bash
   make migrate
   ```
5. Run tests:
   ```bash
   make test
   ```

6. (Optional) Build the native Android client:
   ```bash
   cd android
   ./gradlew :app:assembleDebug
   ```
   - Requires JDK 17+ and Android SDK/NDK (Android Studio is the quickest path).
   - The app uses `BuildConfig.API_URL` (defaults to `http://10.0.2.2:8000`) – override it via `local.properties` or by adjusting `app/build.gradle.kts`.
   - For Google One-Tap on Android, add `GOOGLE_WEB_CLIENT_ID=<your-server-client-id>` to `android/local.properties` (same value used by the backend OAuth flow).
   - Run `./gradlew test` inside `android/` to exercise the view-model unit tests.

The `infra/docker-compose.yml` file wires up PostgreSQL, Redis, MinIO, backend, and Nginx. The mobile apps can connect via Metro/Android emulator or use the backend’s exposed URL.

## Android Kotlin App Highlights
- **Modern stack:** Jetpack Compose + Material 3, Navigation Compose, DataStore, Retrofit/OkHttp with Kotlin Serialization, Coroutines, and Kotlin 2.0 tooling.
- **Feature parity:** Auth flow (email/password + OTP), provider discovery, job list + creation form, chat placeholder, session persistence, and bilingual UX (English/Swahili) matching the original React Native experience.
- **Lean dependencies:** Only core AndroidX/Compose, networking, and serialization libraries to keep builds fast while using the latest stable releases.
- **Dev speed focused:** Centralized `HubiContainer` for simple dependency access, view-model factories for Compose screens, and composition locals for app strings/toggles.

## Next Steps
- Flesh out the backend FastAPI modules, models, and services (Step 2 of the implementation plan).
- Implement the React Native app screens, hooks, and localization (Step 3).
- Add Terraform stubs, CI workflows, seed data, and detailed docs (Step 4).
