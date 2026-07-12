import type { ApiResponse, AuthTokens, RegistrationRole, User } from "@/lib/types";
import { API_URL, apiClient, getAccessToken } from "./client";

export async function register(payload: {
  fullName: string;
  email: string;
  password: string;
  phoneNumber: string;
  countryCode?: string;
  role: RegistrationRole;
}) {
  const { data } = await apiClient.post<ApiResponse<User>>("/api/v1/auth/register", payload);
  return data;
}

export async function login(email: string, password: string, rememberMe = false) {
  const { data } = await apiClient.post<ApiResponse<AuthTokens>>("/api/v1/auth/login", {
    email,
    password,
    rememberMe,
  });
  return data;
}

export async function refresh(refreshToken: string) {
  const { data } = await apiClient.post<ApiResponse<AuthTokens>>("/api/v1/auth/refresh", {
    refreshToken,
  });
  return data;
}

export async function verifyEmail(email: string, otp: string) {
  const { data } = await apiClient.post<ApiResponse<void>>("/api/v1/auth/verify-email", {
    email,
    otp,
  });
  return data;
}

export async function resendVerification(email: string) {
  const { data } = await apiClient.post<ApiResponse<void>>(
    `/api/v1/auth/resend-verification?email=${encodeURIComponent(email)}`
  );
  return data;
}

export async function forgotPassword(email: string) {
  const { data } = await apiClient.post<ApiResponse<void>>("/api/v1/auth/forgot-password", { email });
  return data;
}

export async function resetPassword(token: string, newPassword: string) {
  const { data } = await apiClient.post<ApiResponse<void>>("/api/v1/auth/reset-password", {
    token,
    newPassword,
  });
  return data;
}

export async function logout(refreshToken?: string, accessTokenOverride?: string) {
  const headers: Record<string, string> = {};
  if (refreshToken) headers["X-Refresh-Token"] = refreshToken;
  const access = accessTokenOverride ?? getAccessToken();
  if (access) headers.Authorization = `Bearer ${access}`;
  const { data } = await apiClient.post<ApiResponse<void>>("/api/v1/auth/logout", {}, { headers });
  return data;
}

export async function logoutAll() {
  const { data } = await apiClient.post<ApiResponse<void>>("/api/v1/auth/logout-all");
  return data;
}

export function getGoogleOAuthUrl() {
  return `${API_URL}/oauth2/authorization/google`;
}

/** Exchange a one-time OAuth authorization code (never put JWTs in the redirect URL). */
export async function exchangeOAuthCode(code: string) {
  const { data } = await apiClient.post<ApiResponse<AuthTokens>>("/api/v1/auth/oauth/exchange", {
    code,
  });
  return data;
}
