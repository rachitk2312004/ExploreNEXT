declare module "react-native-razorpay" {
  export type RazorpayCheckoutOptions = {
    key: string;
    amount: string | number;
    currency: string;
    order_id?: string;
    subscription_id?: string;
    name?: string;
    description?: string;
    prefill?: { email?: string; contact?: string; name?: string };
    theme?: { color?: string };
    notes?: Record<string, string>;
  };

  export type RazorpaySuccess = {
    razorpay_payment_id: string;
    razorpay_order_id?: string;
    razorpay_subscription_id?: string;
    razorpay_signature: string;
  };

  const RazorpayCheckout: {
    open: (options: RazorpayCheckoutOptions) => Promise<RazorpaySuccess>;
  };

  export default RazorpayCheckout;
}
