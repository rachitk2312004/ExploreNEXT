# Razorpay Setup — ExploreNEXT

## Dashboard configuration

1. Create a Razorpay account and switch to **Live** mode for production (Test mode for staging).
2. **Settings → API Keys**: generate Key Id + Key Secret.
3. **Settings → Webhooks**: add endpoint
   `https://api.explorenext.com/api/v1/finance/webhooks/razorpay`
4. Subscribe to events:
   - `payment.authorized`
   - `payment.captured`
   - `payment.failed`
   - `order.paid`
   - `refund.created`
   - `refund.processed`
   - `refund.failed`
5. Copy the **Webhook Secret** into `RAZORPAY_WEBHOOK_SECRET`.

## Environment variables

| Variable | Required | Description |
|----------|----------|-------------|
| `PAYMENT_PROVIDER` | yes | `RAZORPAY` (prod) or `MOCK` (local) |
| `RAZORPAY_KEY_ID` | when Razorpay | Public key (`rzp_live_…` / `rzp_test_…`) |
| `RAZORPAY_KEY_SECRET` | when Razorpay | Secret key (server only) |
| `RAZORPAY_WEBHOOK_SECRET` | prod Razorpay | Webhook signing secret |

Production startup **fails** if `PAYMENT_PROVIDER=RAZORPAY` and keys/webhook secret are missing.

## Payment flow

```
Guest → POST /api/v1/finance/orders
      → POST /api/v1/finance/payments   (provider=RAZORPAY)
      ← { checkoutKey, providerOrderId, amountMinor, … }
      → Razorpay Checkout (web / mobile SDK)
      → POST /api/v1/finance/payments/verify
         { paymentId, razorpayOrderId, razorpayPaymentId, razorpaySignature }
      ← CAPTURED payment
Webhook (async) → same capture path (idempotent)
```

Server never trusts the client alone: verify uses HMAC-SHA256 of
`order_id|payment_id` with `RAZORPAY_KEY_SECRET`, then looks up the payment at Razorpay
and checks amount/currency/order.

## Local development

```bash
PAYMENT_PROVIDER=MOCK   # auto-captures, no Checkout
# or
PAYMENT_PROVIDER=RAZORPAY
RAZORPAY_KEY_ID=rzp_test_…
RAZORPAY_KEY_SECRET=…
RAZORPAY_WEBHOOK_SECRET=…   # optional in non-prod
```

Forward webhooks locally with [ngrok](https://ngrok.com/) or Razorpay CLI.

## Mobile

`react-native-razorpay` requires a **dev/production build** (`expo prebuild` + native run).
It does **not** work in Expo Go.
