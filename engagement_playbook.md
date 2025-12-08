# Hubi Early-User Engagement Playbook

This is a non-technical overview the whole team (product, business, engineering) can align on.

## Goal
Help first-time visitors feel that Hubi is active, trustworthy, and worth trying—before they have any bookings in the system.

---

## 1. “What’s Happening on Hubi” Feed

**What users see**
- A lightweight activity strip on the Discover screen that highlights recent marketplace events (e.g., “New electrician joined in Mwenge,” “3 house-cleaning jobs completed today in Kawe,” “Rose just earned a 5★ review”).
- Optional promotional cards (“10% off your first booking this week”) mixed in.

**Why it matters**
- Signals that Hubi is alive without requiring the user to dig deep.
- Creates social proof (“people like me use this”).

**Implementation notes (for devs)**
- Can be seeded with curated data or automated from backend metrics.
- Render as horizontally scrollable cards so it doesn’t block the main provider grid.

---

## 2. Instant Communication (Chat + Push)

**What users experience**
- After sending a booking request, both customer and provider get an in-app chat thread plus push notifications so they can coordinate immediately.
- Even if they never used Hubi before, they see that messaging happens inside the app, not via external SMS/WhatsApp.

**Why it matters**
- Reduces “I sent a request, now what?” anxiety.
- Keeps users inside Hubi for follow-up, increasing trust and completion rate.

**Implementation notes**
- Backend already plans WebSocket chat; client needs a basic conversation UI tied to each booking/job ID.
- Push notifications bridge the gap when the other party is offline.

---

## 3. Gentle Conversion Nudges

**User-facing tactics**
- Limited-time offers (“First clean free inspection”), badges (“Verified 5★ cleaner”), and testimonials surfaced near call-to-action buttons.
- Interactive mock booking: users can simulate choosing a provider and see the confirmation screen without entering personal data.

**Why it matters**
- Gives fence-sitters a concrete reason to try Hubi now rather than “maybe later.”
- Builds confidence by letting them preview the process risk-free.

**Implementation notes**
- Business team supplies promo rules and testimonial copy.
- Engineering adds a lightweight “demo booking” flow that never hits production APIs but shows the UX.

---

### How to Roll Out
1. **Design + Content** – Define visual style and copy for the feed cards, promo badges, and mock booking screens.
2. **Engineering** – 
   - Add feed endpoint/stubbed data support, chat UI, and push wiring.
   - Build the mock booking path + gating for promos.
3. **Testing & Metrics** – QA ensures feed + chat do not regress existing flows; instrument funnels to see if new users reach booking more often.

This roadmap gives business partners a clear message (“we’re showcasing marketplace activity, enabling instant chat, and offering incentives”), while devs know exactly which features to prioritize.***
