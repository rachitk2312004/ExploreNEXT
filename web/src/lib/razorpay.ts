/**
 * Loads Razorpay Checkout.js once and opens the payment modal.
 * Never trusts client success alone — always call /finance/payments/verify afterwards.
 */

export type RazorpayCheckoutOptions = {
  key: string;
  amount: number; // minor units (paise)
  currency: string;
  name?: string;
  description?: string;
  order_id?: string;
  subscription_id?: string;
  prefill?: { name?: string; email?: string; contact?: string };
  notes?: Record<string, string>;
  theme?: { color?: string };
};

export type RazorpaySuccessResponse = {
  razorpay_payment_id: string;
  razorpay_order_id?: string;
  razorpay_subscription_id?: string;
  razorpay_signature: string;
};

type RazorpayInstance = {
  open: () => void;
  on: (event: string, handler: (response: { error: { description?: string; code?: string } }) => void) => void;
};

type RazorpayConstructor = new (
  options: RazorpayCheckoutOptions & {
    handler: (response: RazorpaySuccessResponse) => void;
    modal?: { ondismiss?: () => void };
  }
) => RazorpayInstance;

declare global {
  interface Window {
    Razorpay?: RazorpayConstructor;
  }
}

let loading: Promise<void> | null = null;

export function loadRazorpayScript(): Promise<void> {
  if (typeof window === "undefined") {
    return Promise.reject(new Error("Razorpay requires a browser environment"));
  }
  if (window.Razorpay) {
    return Promise.resolve();
  }
  if (loading) {
    return loading;
  }
  loading = new Promise((resolve, reject) => {
    const script = document.createElement("script");
    script.src = "https://checkout.razorpay.com/v1/checkout.js";
    script.async = true;
    script.onload = () => resolve();
    script.onerror = () => {
      loading = null;
      reject(new Error("Failed to load Razorpay Checkout"));
    };
    document.body.appendChild(script);
  });
  return loading;
}

export async function openRazorpayCheckout(
  options: RazorpayCheckoutOptions
): Promise<RazorpaySuccessResponse> {
  await loadRazorpayScript();
  if (!window.Razorpay) {
    throw new Error("Razorpay SDK not available");
  }

  return new Promise((resolve, reject) => {
    const rzp = new window.Razorpay!({
      ...options,
      handler: (response) => resolve(response),
      modal: {
        ondismiss: () => reject(new Error("Payment cancelled")),
      },
    });
    rzp.on("payment.failed", (response) => {
      reject(new Error(response.error?.description ?? "Payment failed"));
    });
    rzp.open();
  });
}
