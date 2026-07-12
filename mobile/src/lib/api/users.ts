import { api } from "../api";
import type { User } from "../../store/auth";

export type Gender = "MALE" | "FEMALE" | "OTHER";
export type IdentityType = "INDIAN" | "FOREIGN";
export type TravelInterest =
  | "BEACHES"
  | "MOUNTAINS"
  | "TEMPLES"
  | "ADVENTURE"
  | "WILDLIFE"
  | "SNOW"
  | "CAFES"
  | "MARKETS"
  | "TREKKING"
  | "HISTORICAL_PLACES"
  | "WATERFALLS"
  | "MUSEUMS"
  | "NIGHTLIFE"
  | "LAKES"
  | "CAMPING"
  | "DESERT";

export interface SubscriptionDetail {
  planType: "FREE" | "PREMIUM";
  status: string;
  entitled: boolean;
  active: boolean;
  paymentProvider?: string;
  razorpaySubscriptionId?: string;
  planName?: string;
  priceAmountPaise?: number;
  currency?: string;
  currentPeriodStart?: string;
  currentPeriodEnd?: string;
  cancelAtPeriodEnd?: boolean;
  startDate?: string;
  expiryDate?: string;
}

export interface SubscriptionCheckoutSession {
  checkoutKey: string;
  subscriptionId: string;
  amountPaise: number;
  currency: string;
  planName: string;
  userEmail?: string;
  userName?: string;
}

export async function completeProfile(payload: {
  dateOfBirth?: string;
  gender?: Gender;
  nationality?: string;
  phoneNumber?: string;
  countryCode?: string;
  interests?: TravelInterest[];
  identityType?: IdentityType;
  aadhaarNumber?: string;
  passportNumber?: string;
}) {
  const { data } = await api.post("/api/v1/users/profile/complete", payload);
  return data;
}

export async function getSubscriptionDetail() {
  const { data } = await api.get<{ data?: SubscriptionDetail }>("/api/v1/users/subscription/detail");
  return data;
}

export async function createSubscriptionCheckout() {
  const { data } = await api.post<{ data?: SubscriptionCheckoutSession }>(
    "/api/v1/users/subscription/checkout"
  );
  return data;
}

export async function verifySubscriptionPayment(payload: {
  razorpayPaymentId: string;
  razorpaySubscriptionId: string;
  razorpaySignature: string;
}) {
  const { data } = await api.post<{ data?: User }>("/api/v1/users/subscription/verify", payload);
  return data;
}

export async function cancelSubscription() {
  const { data } = await api.post<{ data?: User }>("/api/v1/users/subscription/cancel");
  return data;
}

/** @deprecated Direct upgrade disabled — use payForPremiumSubscription() */
export async function upgradeSubscription() {
  const { data } = await api.post("/api/v1/users/subscription/upgrade");
  return data;
}

export async function uploadDocument(
  uri: string,
  fileName: string,
  mimeType: string,
  documentType: "AADHAAR_FRONT" | "PASSPORT"
) {
  const form = new FormData();
  form.append("file", { uri, name: fileName, type: mimeType } as never);
  form.append("documentType", documentType);
  const { data } = await api.post("/api/v1/users/documents/upload", form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}
