# Payments & Background Jobs — ExploreNEXT (Phase 12)

The finance stack lives in `booking-service/…/finance/**`. It is currently **synchronous,
in-process, and stub-backed**. This document is the authoritative list of payment launch blockers.

## Current state

- **Provider SPI** (`spi/PaymentProvider.java`) is clean, but every gateway is a stub:
  `RazorpayPaymentProvider` / `StripePaymentProvider` / `PayPalPaymentProvider` extend
  `AbstractStubPaymentProvider`, which fabricates IDs and **`verifyWebhookSignature()` returns
  `false` unconditionally** — so **real provider webhooks are always rejected (401)**.
- `MockPaymentProvider` accepts only the literal signature `"mock-sig"`; `WebhookService` passes an
  **empty secret**. The mock webhook route is `permitAll`.

## Payment launch blockers

| # | Gap | Evidence | Severity | Fix required before launch |
|---|-----|----------|----------|----------------------------|
| P1 | All gateways are stubs (no SDK/HTTP/keys) | `AbstractStubPaymentProvider.java` | Critical | Integrate real Razorpay/Stripe SDKs; per-env keys |
| P2 | Webhook signature always fails for real providers; secret hard-coded `""` | `AbstractStubPaymentProvider.java:42`, `WebhookService.java:34` | Critical | Per-provider HMAC verification using configured signing secret |
| P3 | Synchronous authorize+capture in request thread | `PaymentService.java` | High | Webhook-driven async state machine; move side-effects off the request path |
| P4 | Idempotency is a non-atomic read; key optional | `IdempotencyService.java`, `InitiatePaymentRequest.java` | High | Atomic insert-or-return (unique key) or Redis SETNX; require `Idempotency-Key` |
| P5 | Refund doesn't reverse partner wallet balances | `SettlementService.reverseSettlement` vs `WalletService.creditPending` | High | Debit pending/available on refund; ledger double-entry |
| P6 | **Platform fee double-counted in partner earnings** | `SettlementService.scheduleFromPayment` | High | **FIXED in Phase 12** — fee now deducted once (`gross − platformFee`); test updated |
| P7 | No retry/DLQ for failed webhooks; `retry_count` + unprocessed query are dead code | `WebhookService.java`, `FinanceWebhookEventRepository.java` | High | Scheduled reprocessor or queue w/ backoff + DLQ + alert |
| P8 | Payout has no real bank rail (`MOCK-BANK-…`) | `PayoutService.processPayout` | High | Integrate payout API (RazorpayX/Stripe Payouts) |
| P9 | Refund id fabricated, gateway result ignored | `FinanceRefundBridge.java` | Medium | Persist real `RefundResult.refundId`/status |
| P10 | Order/settlement numbers = timestamp+random (collision-prone) | `OrderService`, `SettlementService` | Medium | DB sequence |
| P11 | Currency hard-coded INR; no minor-unit conversion | `FinancePayment`, `WalletService` | Medium | Currency-aware amounts + validation |
| P12 | No provider reconciliation job | (absent) | Medium | Daily settlement reconciliation vs provider report |

Money-type handling itself is sound (`BigDecimal`, scale 2, `HALF_UP`).

## Recommended payment hardening architecture

```
initiatePayment  → create provider order (real SDK) → return client secret
provider webhook → verify HMAC (per-provider secret)
                 → idempotent upsert of FinanceWebhookEvent (unique event id)
                 → drive order/payment state machine (authorized→captured)
                 → credit partner wallet (ledger entry)
failed webhook   → retry with exponential backoff → DLQ after N → alert
refund webhook   → mark refund, DEBIT partner wallet, reverse settlement
nightly job      → reconcile provider settlement report vs finance_settlements
```

## Background jobs / schedulers

`@EnableScheduling` is only in booking-service. Four hold-expiry pollers:

| Class | Schedule | Error handling | Status |
|-------|----------|----------------|--------|
| `HotelBookingScheduler` | fixedDelay 300s | none | pool fixed (4 threads) |
| `HouseBookingScheduler` | fixedDelay 300s | none | pool fixed |
| `HostelBookingScheduler` | fixedDelay 300s | none | pool fixed |
| `TaxiBookingScheduler` | fixedDelay 120s | none | pool fixed |

**Phase 12**: added `spring.task.scheduling.pool.size: 4` so a slow sweep no longer blocks the
others. **Still recommended**: try/catch + failure metric per run, and distributed locking
(ShedLock) so jobs don't double-run across replicas. No message queue exists — payment capture,
settlement, invoicing, and notifications all run inline in the request transaction.
