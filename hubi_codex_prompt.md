Here’s a single, copy-pasteable **codex-cli prompt** to build the **Local Services Marketplace (“Hubi”)** with a **React Native** frontend and a **Python** backend. It’s opinionated, end-to-end, and includes infra, tests, seed data, and monetization hooks for Tanzania (mobile money + WhatsApp). Tweak names as you like.

---

# Codex-CLI Prompt: Hubi Marketplace App

> Build a production-ready “Hubi” local services marketplace with:
> - **Frontend:** React Native (Expo recommended, but plain RN is fine)  
> - **Backend:** Python (FastAPI), PostgreSQL, Redis, Celery (background jobs), Docker  
> - **Auth:** Email/password + OTP via SMS (pluggable), JWT access/refresh tokens  
> - **Payments (Tanzania):** Abstraction for mobile money (Vodacom M-Pesa, Tigo Pesa, Airtel Money) with sandbox/mock provider + webhook handling; commission per booking (default 7.5%, configurable)  
> - **Chat & Contact:** In-app messaging (WebSocket), and one-tap **WhatsApp deep-link** fallback (pre-filled message)  
> - **Localization:** English + Swahili (i18n ready, copy in JSON)  
> - **Deployment:** Docker Compose for dev; Terraform stubs + Dockerfiles for prod (single-VM or ECS). Nginx reverse proxy.  
> - **Observability/Security:** Structured logs, request IDs, Sentry hooks, rate limiting, CORS, input validation, OWASP best practices  
> - **Testing:** Unit + API tests (pytest), E2E smoke (Detox for RN or alternative note), CI config (GitHub Actions)  
> - **Licensing:** MIT

---

## Core Product
Two roles: **Customer** (books jobs) and **Provider** (offers services).

### Primary flows
1. Customer searches by category/location → views provider card → requests job → provider accepts → customer pays deposit → job completes → payout minus commission → both leave ratings.  
2. Alternative: Customer contacts provider via WhatsApp deep-link if chat is slow (still tracked).

---

## Data Models (PostgreSQL via SQLAlchemy)

- **User:** id, role {customer|provider|admin}, name, phone (E.164), email, hashed_password, avatar_url, languages[], is_verified, kyc_status, created_at  
- **ProviderProfile:** id, user_id(FK), categories[], hourly_rate, service_area_geojson (optional), bio, years_experience, avg_rating, jobs_completed, is_featured  
- **Address:** id, user_id(FK), label, line1, ward, district, region, lat, lng  
- **ServiceCategory:** id, slug, name_en, name_sw, icon  
- **Job:** id, customer_id(FK), provider_id(FK), category_id(FK), title, description, photos[], location(lat,lng), scheduled_at, status {requested|accepted|in_progress|completed|cancelled}, price_quote, currency (TZS), commission_rate, created_at, updated_at  
- **Payment:** id, job_id(FK), amount_gross, commission_amount, provider_payout, currency, status {initiated|pending|paid|failed|refunded}, channel {mpesa|tigopesa|airtel|mock}, external_ref, created_at  
- **ChatMessage:** id, job_id(FK), sender_user_id(FK), body, media_url, created_at  
- **Review:** id, job_id(FK), reviewer_user_id(FK), reviewee_user_id(FK), rating(1–5), comment, created_at  
- **OTP:** id, phone, code_hash, expires_at, attempts  
- **AdminAudit:** id, actor_user_id, action, entity, entity_id, meta(jsonb), created_at

---

## Backend (FastAPI)

### Structure
```bash
backend/
  app/
    main.py
    config.py (env vars)
    deps.py
    db.py (SQLAlchemy+Alembic)
    models/*.py
    schemas/*.py (pydantic)
    api/v1/
      auth.py
      users.py
      providers.py
      categories.py
      jobs.py
      payments.py
      chat.py
      reviews.py
      uploads.py
    services/
      payments/
        base.py
        mock.py
        mpesa.py
        tigopesa.py
        airtel.py
      sms/
        base.py + mock.py
      whatsapp.py
      geo.py
      emails.py
    tasks/
      celery_app.py
      send_otp.py
      settle_payouts.py
      nightly_metrics.py
    middleware/
      logging.py, request_id.py, rate_limit.py
  tests/
  Dockerfile
  alembic/
  requirements.txt
```

### Features
- JWT access/refresh, password or phone-OTP login  
- Provider onboarding with KYC doc upload  
- Search by category, distance, rating, price  
- Job lifecycle: create, accept, start, complete, cancel  
- Mobile money payments via mock/sandbox providers  
- Webhook verification with HMAC  
- Async payouts and review system  
- WebSocket chat per Job  
- WhatsApp deep-link with message template  
- File uploads via pre-signed S3 URLs  
- Admin endpoints for audits, bans, and feature toggling

---

## Frontend (React Native)

### Structure
```bash
mobile/
  app/
    screens/
      Auth/{Login,VerifyOtp,Signup}
      Home/{Discover,Search,Category}
      Provider/{Onboarding,Profile,EditProfile}
      Job/{Create,Details,Track}
      Payments/{Checkout,Status}
      Chat/{Thread}
      Account/{Settings,Addresses,Language}
    components/{ProviderCard,RatingStars,PriceTag,MapPreview,ImagePicker,PhoneInput}
    i18n/{en.json, sw.json}
    hooks/, lib/, services/api.ts
  package.json, tsconfig.json, .env.example
```

### Requirements
- TypeScript  
- State: React Query + Zustand (or Redux Toolkit)  
- Forms: react-hook-form + zod  
- Navigation: React Navigation  
- Maps: react-native-maps  
- Realtime chat via WebSocket client  
- i18n toggle (English/Swahili)  
- WhatsApp deep-link button with template:  
  _"Habari, ningependa huduma ya **{category}** kwa **{date}**, Job ID: {jobId}"_  
- Payment polling for status updates

---

## API Endpoints (examples)
- `POST /v1/auth/signup`
- `POST /v1/auth/login`
- `POST /v1/jobs`
- `POST /v1/payments/initiate`
- `POST /v1/payments/webhook/{provider}`
- `GET /v1/providers`
- `GET /v1/categories`
- `POST /v1/reviews`
- `GET /v1/me`

---

## Commission & Pricing
- Default commission 7.5% (configurable)  
- Provider sets hourly rate; Job price negotiable at acceptance.

---

## Seed Data
- 10 categories (e.g., plumbing, electrical, cleaning, tutoring, boda, carpentry, painting, masonry, appliance repair, beauty).  
- 50 providers around Dar es Salaam with realistic coordinates.  
- 20 customers with addresses.

---

## Infrastructure & Dev Experience

```
/hubi
  mobile/
  backend/
  infra/
    docker-compose.yml
    nginx/
  README.md
```

### Docker Compose
Includes Postgres, Redis, MinIO, backend (Uvicorn), and Nginx.

### Makefile Scripts
- `make dev`
- `make test`
- `make lint`
- `make seed`
- `make migrate`

### CI/CD
- GitHub Actions: Lint, Tests, Build Docker Images

---

## Security
- Argon2/Bcrypt password hashing  
- E.164 phone storage  
- Input validation  
- Pagination + rate limiting  
- No sensitive payment data stored  
- HMAC verification for webhooks

---

## Observability
- JSON logs with request IDs  
- `/healthz` endpoint  
- Basic latency/status metrics  
- Sentry integration stub

---

## Acceptance Criteria (MVP)
1. Customer can book, chat, and complete a job.  
2. Provider can onboard, accept, and complete jobs.  
3. Payments flow through mock mobile money.  
4. Reviews update provider ratings.  
5. WhatsApp deep-link works.  
6. English/Swahili toggle functions.  
7. All tests pass and `docker-compose up` runs full stack.

---

## Optional Enhancements
- Push notifications (Expo)  
- Provider calendar  
- Map clustering  
- KYC document review  
- Push payments via real mobile money APIs

---

## Deliverables
- Full repo with structure above.  
- **README** with `.env` templates, seed data, and payment docs.  
- Postman collection for endpoints.  
- Clean, mobile-first UI with Swahili examples.

