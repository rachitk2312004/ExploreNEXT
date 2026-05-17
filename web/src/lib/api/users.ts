import type { ApiResponse, Gender, IdentityType, TravelInterest, User } from "@/lib/types";
import { apiClient } from "./client";

export async function getCurrentUser() {
  const { data } = await apiClient.get<ApiResponse<User>>("/api/v1/users/me");
  return data;
}

export async function completeProfile(payload: {
  dateOfBirth?: string;
  gender?: Gender;
  nationality?: string;
  phoneNumber?: string;
  countryCode?: string;
  interests: TravelInterest[];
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

export async function upgradeSubscription() {
  const { data } = await apiClient.post<ApiResponse<User>>("/api/v1/users/subscription/upgrade");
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
