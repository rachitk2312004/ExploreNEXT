import type { ApiResponse, Gender, IdentityType, TravelInterest, User } from "@/lib/types";
import { apiClient } from "./client";
import { refreshAuthSession } from "./session";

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

export async function getCurrentUser() {
  const { data } = await apiClient.get<ApiResponse<User>>("/api/v1/users/me");
  return data;
}

export async function getSubscriptionDetail() {
  const { data } = await apiClient.get<ApiResponse<SubscriptionDetail>>("/api/v1/users/subscription/detail");
  return data;
}

export async function createSubscriptionCheckout() {
  const { data } = await apiClient.post<ApiResponse<SubscriptionCheckoutSession>>(
    "/api/v1/users/subscription/checkout"
  );
  return data;
}

export async function verifySubscriptionPayment(payload: {
  razorpayPaymentId: string;
  razorpaySubscriptionId: string;
  razorpaySignature: string;
}) {
  const { data } = await apiClient.post<ApiResponse<User>>("/api/v1/users/subscription/verify", {
    razorpayPaymentId: payload.razorpayPaymentId,
    razorpaySubscriptionId: payload.razorpaySubscriptionId,
    razorpaySignature: payload.razorpaySignature,
  });
  return data;
}

export async function cancelSubscription() {
  const { data } = await apiClient.post<ApiResponse<User>>("/api/v1/users/subscription/cancel");
  return data;
}

/** @deprecated Direct upgrade disabled — use payForPremiumSubscription() */
export async function upgradeSubscription() {
  const { data } = await apiClient.post<ApiResponse<User>>("/api/v1/users/subscription/upgrade");
  return data;
}

/** After verified payment, refresh JWT for SUBSCRIBED_USER role. */
export async function syncAuthAfterSubscriptionPayment(): Promise<User | null> {
  return refreshAuthSession();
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
  const { data } = await apiClient.post<ApiResponse<User>>("/api/v1/users/profile/complete", payload);
  return data;
}

export async function updateProfile(payload: {
  fullName?: string;
  dateOfBirth?: string;
  gender?: Gender;
  nationality?: string;
  interests?: TravelInterest[];
}) {
  const { data } = await apiClient.put<ApiResponse<User>>("/api/v1/users/profile", payload);
  return data;
}

export async function uploadDocument(file: File, documentType: string) {
  const form = new FormData();
  form.append("file", file);
  form.append("documentType", documentType);
  const { data } = await apiClient.post<ApiResponse<User>>("/api/v1/users/documents/upload", form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}
