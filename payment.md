# Payment Integration Discussion

## Current State
- Jobs have `price_expectation` field (customer's budget)
- No actual payment processing implemented
- Backend has Payment model skeleton (see `app/schemas/job.py`)

## Key Questions to Decide

### 1. Payment Methods
- **Cash**: Customer pays provider directly after service
- **Mobile Money**: M-Pesa, Tigo Pesa, Airtel Money
- **Mixed**: Allow both options per booking

### 2. Payment Timing
| Scenario | When to Pay | Use Case |
|----------|-------------|----------|
| Pay on completion | After job marked "completed" | Most services |
| Advance/Deposit | Before job starts | High-value jobs, materials needed |
| Milestone payments | Partial payments at stages | Construction, long projects |

### 3. Commission Collection Strategy
| Model | How it works | Pros | Cons |
|-------|--------------|------|------|
| **Platform holds payment** | Customer pays Hubi, Hubi pays provider minus commission | Guaranteed commission | Requires mobile money integration, float management |
| **Provider pays commission** | Provider pays Hubi weekly/monthly subscription or per-job fee | Simpler, cash jobs work | Collection risk, provider friction |
| **Transaction fee** | Small % added to customer payment | Transparent | Customers may resist |

### 4. Mobile Money Integration Options

#### M-Pesa (Vodacom Tanzania)
- API: Vodacom M-Pesa API (requires business account)
- Features: C2B (customer to business), B2C (business to customer)
- Settlement: T+1 typically

#### Tigo Pesa
- API: Tigo Pesa Open API
- Similar C2B/B2C capabilities

#### Aggregators (Recommended for MVP)
- **Selcom**: Single API for multiple mobile money providers
- **DPO Group**: Pan-African payment gateway
- **Flutterwave**: Supports Tanzania mobile money

### 5. Proposed Flow Options

#### Option A: Cash First (Simplest MVP)
```
1. Customer books service
2. Provider completes job
3. Customer pays provider in cash
4. Provider marks job "completed"
5. (Future) Provider pays Hubi commission via mobile money
```

#### Option B: Mobile Money Escrow
```
1. Customer books service
2. Customer pays to Hubi escrow (mobile money)
3. Provider completes job
4. Customer confirms completion
5. Hubi releases payment to provider (minus commission)
```

#### Option C: Hybrid (Flexible)
```
1. Customer selects payment method at booking:
   - "Cash" → Flow A
   - "Mobile Money" → Flow B
2. Provider sees payment method before accepting
3. Different commission rates possible per method
```

### 6. UI Changes Needed

#### Booking Screen
- Add payment method selector (Cash / M-Pesa / Tigo Pesa)
- Show total with any platform fees
- For mobile money: payment confirmation step

#### Job Status Screen (Customer)
- Show payment status
- "Pay Now" button for mobile money
- Receipt/confirmation after payment

#### Provider Dashboard
- Show expected payment amount
- Payment method indicator
- Earnings summary

### 7. Backend Changes Needed

#### Database
- `payments` table (exists, needs expansion)
- `payment_method` field on jobs
- `payment_status` tracking

#### API Endpoints
- `POST /v1/payments/initiate` - Start mobile money payment
- `POST /v1/payments/callback` - Receive payment confirmation
- `GET /v1/payments/{job_id}` - Payment status

#### External Integrations
- Mobile money provider API
- Webhook handlers for payment confirmations
- Reconciliation system

### 8. Regulatory Considerations (Tanzania)
- Bank of Tanzania regulations for payment aggregation
- KYC requirements for providers receiving payments
- Transaction limits per mobile money provider

## Recommended MVP Approach

**Phase 1**: Cash payments only
- Add `payment_method: "cash"` field
- Provider marks completion, payment handled offline
- Focus on service delivery flow

**Phase 2**: Mobile money for customer payments
- Integrate one provider (M-Pesa or aggregator)
- Customer pays to Hubi, Hubi pays provider
- Commission automatically deducted

**Phase 3**: Advanced features
- Advance payments for selected categories
- Dispute resolution flow
- Provider payout scheduling

## Next Steps
1. Decide on Phase 1 vs Phase 2 for initial launch
2. If Phase 2: Select payment provider/aggregator
3. Design detailed UI mockups for payment flow
4. Estimate integration timeline

---

## APPROVED IMPLEMENTATION PLAN (December 2024)

### Overview

We are implementing a **client confirmation + payment** flow where:
1. Provider marks job as complete
2. Client confirms work was done + rates the provider
3. Payment is triggered based on payment method (Mobile Money or Cash)
4. Platform fee is captured

### Flow Diagrams

#### Mobile Money Payment Flow
```
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│  Provider       │     │  Client         │     │  Hubi Platform  │
│  completes job  │────▶│  receives       │     │                 │
│                 │     │  notification   │     │                 │
└─────────────────┘     └────────┬────────┘     └─────────────────┘
                                 │
                                 ▼
                        ┌─────────────────┐
                        │  Client reviews │
                        │  + confirms     │
                        │  + rates (1-5⭐) │
                        └────────┬────────┘
                                 │
                                 ▼
                        ┌─────────────────┐     ┌─────────────────┐
                        │  Mobile Money   │────▶│  Selcom API     │
                        │  payment screen │     │  processes      │
                        └─────────────────┘     └────────┬────────┘
                                                         │
                                 ┌───────────────────────┘
                                 ▼
                        ┌─────────────────┐
                        │  Payment split: │
                        │  • Provider gets│
                        │    (amount-fee) │
                        │  • Hubi gets    │
                        │    platform fee │
                        └────────┬────────┘
                                 │
                                 ▼
                        ┌─────────────────┐
                        │  Job marked     │
                        │  PAID + RATED   │
                        └─────────────────┘
```

#### Cash Payment Flow
```
┌─────────────────┐     ┌─────────────────┐
│  Provider       │────▶│  Client         │
│  completes job  │     │  receives       │
│                 │     │  notification   │
└─────────────────┘     └────────┬────────┘
                                 │
                                 ▼
                        ┌─────────────────┐
                        │  Client reviews │
                        │  + confirms     │
                        │  + rates (1-5⭐) │
                        │  + commits to   │
                        │    pay X amount │
                        │    in cash      │
                        └────────┬────────┘
                                 │
                                 ▼
                        ┌─────────────────┐
                        │  Client pays    │
                        │  provider CASH  │
                        │  (offline)      │
                        └────────┬────────┘
                                 │
                                 ▼
┌─────────────────┐     ┌─────────────────┐
│  Provider       │◀────│  Provider       │
│  confirms       │     │  receives cash  │
│  receipt        │     │                 │
└────────┬────────┘     └─────────────────┘
         │
         ▼
┌─────────────────┐     ┌─────────────────┐
│  Provider pays  │────▶│  Selcom API     │
│  platform fee   │     │  processes      │
│  via Mobile     │     │  fee payment    │
│  Money          │     │                 │
└─────────────────┘     └────────┬────────┘
                                 │
                                 ▼
                        ┌─────────────────┐
                        │  Job marked     │
                        │  PAID + RATED   │
                        └─────────────────┘
```

### Job Status Flow

```
pending → accepted → in_progress → provider_completed → client_confirmed → paid
                                          │                    │
                                          │                    └──▶ (rating stored)
                                          │
                                          └──▶ auto_confirmed (after 48-72 hours)
```

### Database Changes

#### Jobs Table Updates
```sql
ALTER TABLE jobs ADD COLUMN payment_method VARCHAR(20) DEFAULT 'cash';
-- Values: 'cash', 'mobile_money'

ALTER TABLE jobs ADD COLUMN client_confirmed_at TIMESTAMP;
ALTER TABLE jobs ADD COLUMN client_confirmed_amount INTEGER;
-- Amount client agreed to pay (in smallest unit, e.g., cents/senti)

ALTER TABLE jobs ADD COLUMN client_rating INTEGER;
-- 1-5 star rating

ALTER TABLE jobs ADD COLUMN client_review TEXT;
-- Optional review text

ALTER TABLE jobs ADD COLUMN platform_fee_paid BOOLEAN DEFAULT FALSE;
ALTER TABLE jobs ADD COLUMN platform_fee_paid_at TIMESTAMP;
ALTER TABLE jobs ADD COLUMN platform_fee_transaction_id VARCHAR(100);
```

#### Payments Table (for transaction records)
```sql
CREATE TABLE payments (
    id SERIAL PRIMARY KEY,
    job_id INTEGER REFERENCES jobs(id),
    payment_type VARCHAR(20), -- 'job_payment', 'platform_fee'
    amount INTEGER NOT NULL,
    currency VARCHAR(3) DEFAULT 'TZS',
    payment_method VARCHAR(20), -- 'mobile_money', 'cash'
    provider VARCHAR(20), -- 'mpesa', 'tigopesa', 'airtelmoney'
    transaction_id VARCHAR(100),
    status VARCHAR(20), -- 'pending', 'completed', 'failed'
    payer_phone VARCHAR(20),
    payee_phone VARCHAR(20),
    created_at TIMESTAMP DEFAULT NOW(),
    completed_at TIMESTAMP,
    metadata JSONB
);
```

### API Endpoints

#### Client Confirmation
```
POST /v1/jobs/{job_id}/client-confirm
Body: {
    "confirmed_amount": 50000,  // Amount in TZS
    "rating": 5,
    "review": "Excellent work!"  // Optional
}
Response: {
    "job": { ... },
    "payment_required": true,  // For mobile money
    "payment_url": "..."       // Redirect to payment
}
```

#### Provider Confirms Cash Receipt
```
POST /v1/jobs/{job_id}/confirm-cash-received
Body: {
    "amount_received": 50000
}
Response: {
    "job": { ... },
    "platform_fee_required": true,
    "platform_fee_amount": 2500,
    "payment_url": "..."  // To pay platform fee
}
```

#### Payment Initiation (Selcom)
```
POST /v1/payments/initiate
Body: {
    "job_id": 123,
    "payment_type": "job_payment",  // or "platform_fee"
    "phone_number": "+255712345678",
    "amount": 50000
}
Response: {
    "transaction_id": "SEL123456",
    "status": "pending",
    "ussd_prompt_sent": true
}
```

#### Payment Callback (from Selcom)
```
POST /v1/payments/callback
Body: {
    "transaction_id": "SEL123456",
    "status": "SUCCESS",
    "amount": 50000,
    ...
}
```

### Platform Fee Structure

| Price Range (TZS) | Platform Fee |
|-------------------|--------------|
| 0 - 10,000        | 500 (fixed)  |
| 10,001 - 50,000   | 5%           |
| 50,001 - 100,000  | 4%           |
| 100,001+          | 3%           |

Minimum fee: TZS 500
Maximum fee: TZS 10,000

### UI Changes

#### MyBookingsScreen (Client) - New States

**When job is `provider_completed`:**
```
┌────────────────────────────────────────┐
│  ✅ Kazi Imekamilika                   │
│                                        │
│  Provider: Hassan Ahmed                │
│  Service: Electrical repair            │
│  Amount: TSh 50,000                    │
│                                        │
│  ⭐⭐⭐⭐⭐  (tap to rate)              │
│                                        │
│  [  Thibitisha Kazi Imefanyika  ]     │
│                                        │
│  💡 Baada ya kuthibitisha, utalipwa   │
│     kupitia Mobile Money              │
└────────────────────────────────────────┘
```

**Rating Dialog:**
```
┌────────────────────────────────────────┐
│  Toa Ukadiriaji                        │
│                                        │
│  Jinsi gani kazi ilifanyika?           │
│                                        │
│       ⭐⭐⭐⭐⭐                        │
│       (tap stars)                      │
│                                        │
│  Maoni (si lazima):                    │
│  ┌──────────────────────────────────┐  │
│  │                                  │  │
│  └──────────────────────────────────┘  │
│                                        │
│  [  Thibitisha na Lipa  ]             │
└────────────────────────────────────────┘
```

#### ProviderJobsScreen - Cash Flow

**When client confirmed (cash payment):**
```
┌────────────────────────────────────────┐
│  ✅ Mteja Amethibitisha                │
│                                        │
│  Client: John Doe                      │
│  Amount agreed: TSh 50,000             │
│  Rating: ⭐⭐⭐⭐⭐                      │
│                                        │
│  Pokea malipo ya cash kutoka kwa      │
│  mteja, kisha bonyeza kuthibitisha    │
│                                        │
│  [  Thibitisha Nimepokea Cash  ]      │
│                                        │
│  💰 Ada ya Hubi: TSh 2,500            │
│     (italipwa baada ya kuthibitisha)  │
└────────────────────────────────────────┘
```

### Notifications

| Event | Recipient | Title | Body |
|-------|-----------|-------|------|
| Provider completes | Client | Kazi Imekamilika | {provider} amekamilisha kazi yako. Tafadhali thibitisha. |
| Client confirms | Provider | Mteja Amethibitisha | {client} amethibitisha kazi. {payment_instruction} |
| Payment received | Provider | Malipo Yamepokelewa | TSh {amount} imepokelewa kutoka kwa {client}. |
| Platform fee due | Provider | Ada ya Hubi | Tafadhali lipa ada ya TSh {fee} kupitia Mobile Money. |

### Considerations & Edge Cases

#### 1. Client doesn't confirm
- **Solution**: Auto-confirm after 48-72 hours
- **Implementation**: Celery task runs every hour, checks for `provider_completed` jobs older than 48 hours, auto-confirms them
- **Rating**: Defaults to 5 stars if auto-confirmed (no penalty to provider)

#### 2. Client disputes quality
- **Solution**: Add "Report Issue" button alongside confirm
- **Flow**: Job goes to `disputed` status, support team reviews
- **UI**: Show dispute form with photo upload and description

#### 3. Payment fails
- **Solution**: Retry mechanism + manual payment option
- **Implementation**: Store failed attempts, allow retry, show manual USSD instructions

#### 4. Provider doesn't pay platform fee (cash jobs)
- **Solution**:
  - Grace period: 7 days to pay
  - Reminder notifications at 3, 5, 7 days
  - After 7 days: Provider account suspended until fee paid
  - Dashboard shows outstanding fees prominently

#### 5. Different phone for payment
- **Solution**: Allow client to enter different phone number for mobile money
- **UI**: Pre-fill with registered phone, allow edit

#### 6. Refunds
- **Solution**: For mobile money, process refund minus transaction fees
- **Implementation**: Admin panel action, creates reverse transaction

### Implementation Phases

#### Phase 1: Client Confirmation + Rating (No Payment)
- [ ] Add database fields
- [ ] Create `/client-confirm` endpoint
- [ ] Update MyBookingsScreen UI
- [ ] Send notification when provider completes
- [ ] Auto-confirm scheduler

#### Phase 2: Mobile Money Integration
- [ ] Integrate Selcom API
- [ ] Payment initiation flow
- [ ] Callback handler
- [ ] Payment status tracking
- [ ] Receipt generation

#### Phase 3: Cash Flow + Platform Fee
- [ ] Provider cash confirmation
- [ ] Platform fee calculation
- [ ] Provider pays fee via Mobile Money
- [ ] Outstanding fee tracking
- [ ] Suspension mechanism

### Selcom Integration Notes

**API Base URL**: `https://apigw.selcommobile.com/v1`

**Required Endpoints**:
- `POST /checkout/create-order` - Initiate USSD push
- `POST /checkout/wallet-payment` - Direct wallet charge
- `GET /checkout/order-status/{order_id}` - Check status

**Credentials Required**:
- API Key
- API Secret
- Vendor ID

**Test Mode**: Use sandbox credentials for development

### Security Considerations

1. **Webhook validation**: Verify Selcom callbacks with signature
2. **Idempotency**: Handle duplicate callbacks gracefully
3. **Amount validation**: Server-side validation of payment amounts
4. **Rate limiting**: Prevent payment initiation spam
5. **Audit logging**: Log all payment attempts and status changes
