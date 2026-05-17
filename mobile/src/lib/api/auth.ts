import { api } from "../api";

export type RegistrationRole = "USER" | "PARTNER";

export async function register(payload: {
  fullName: string;
  email: string;
  password: string;
  phoneNumber: string;
  countryCode?: string;
  role: RegistrationRole;
  businessName?: string;
  businessType?: string;
  businessAddress?: string;
  contactNumber?: string;
}) {
  const { data } = await api.post("/api/v1/auth/register", payload);
  return data;
}

export async function verifyEmail(email: string, otp: string) {
  const { data } = await api.post("/api/v1/auth/verify-email", { email, otp });
  return data;
}

export async function resendVerification(email: string) {
  const { data } = await api.post(
    `/api/v1/auth/resend-verification?email=${encodeURIComponent(email)}`
  );
  return data;
}

export async function forgotPassword(email: string) {
  const { data } = await api.post("/api/v1/auth/forgot-password", { email });
  return data;
}

export async function resetPassword(token: string, newPassword: string) {
  const { data } = await api.post("/api/v1/auth/reset-password", { token, newPassword });
  return data;
}
