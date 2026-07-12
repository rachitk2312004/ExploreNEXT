# Payments & Background Jobs — ExploreNEXT

The finance stack lives in `booking-service/…/finance/**`.

## Payment providers

| Provider | Status |
|----------|--------|
| **MOCK** | In-process gateway for local/dev. Auto-captures on initiate. |
| **RAZORPAY** | **Production-ready.** Official `razorpay-java` SDK. Creates Orders, verifies Checkout + webhook signatures, captures, refunds, lookups. |
| STRIPE / PAYPAL | Still stubs (`AbstractStubPaymentProvider`) — not for production. |

Select with `PAYMENT_PROVIDER=MOCK|RAZORPAY` (`app.payment.provider`).

See **[razorpay-setup.md](./razorpay-setup.md)** for dashboard + env configuration.

## Flow (Razorpay)

1. `POST /api/v1/finance/orders` — create `FinanceOrder` (coupon-aware totals from vertical quote).
2. `POST /api/v1/finance/payments` — create `FinancePayment` + Razorpay Order; returns `checkoutKey`, `providerOrderId`, `amountMinor`.
3. Client opens Razorpay Checkout (web Checkout.js / mobile `react-native-razorpay`).
4. `POST /api/v1/finance/payments/verify` — HMAC signature + provider lookup + amount/currency/order checks → `CAPTURED`.
5. Side effects (idempotent): mark order paid, invoice, settlement, partner wallet credit, notifications, audit.
6. Webhook `POST /api/v1/finance/webhooks/razorpay` — same capture path; duplicate `eventId` ignored.

## Idempotency

| Concern | Mechanism |
|---------|-----------|
| Duplicate payment create | `finance_payments.idempotency_key` unique + read-before-write |
| Duplicate capture | status guard in `PaymentService.completeCapture` |
| Duplicate settlement | `scheduleFromPayment` returns existing settlement for order |
| Duplicate invoice | `generateForOrder` returns existing invoice |
| Duplicate webhook | unique `(provider, event_id)` on `finance_webhook_events` |
| Duplicate wallet credit | settlement idempotency prevents second credit |

## Refunds

`FinanceRefundBridge.disburse` → `PaymentService.processRefundWithResult` → Razorpay refund API →
wallet clawback via `SettlementService.reverseSettlement(orderId, amount)` → audit + notifications.
Provider refund id is persisted on `PlatformRefund`.

## Known limitations

- Stripe/PayPal remain stubs.
- Payout bank rail is still mock (`MOCK-BANK-…`).
- No nightly provider reconciliation job yet.
- Schedulers lack ShedLock (multi-instance double-run risk for hold expiry only).
