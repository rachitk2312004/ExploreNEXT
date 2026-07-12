import { isAxiosError } from "axios";
import type { ApiResponse } from "@/lib/types";

/** Human-readable message from auth/API error responses. */
export function getApiErrorMessage(error: unknown, fallback = "Something went wrong"): string {
  if (isAxiosError<ApiResponse<unknown>>(error)) {
    const body = error.response?.data;
    const code = getApiErrorCode(error);
    if (code) {
      const mapped = mapProviderErrorCode(code);
      if (mapped) return mapped;
    }
    if (body?.message) return body.message;
    if (body?.errors) {
      const first = Object.values(body.errors)[0];
      if (first) return first;
    }
    if (error.response?.status === 409) return "This email or phone is already registered.";
    if (error.response?.status === 400) return "Please check your details and try again.";
  }
  if (error instanceof Error && error.message && !error.message.includes("status code")) {
    return error.message;
  }
  return fallback;
}

export function getApiErrorCode(error: unknown): string | undefined {
  if (!isAxiosError<ApiResponse<unknown>>(error)) return undefined;
  const errors = error.response?.data?.errors;
  if (errors && typeof errors === "object" && "code" in errors) {
    return String((errors as { code?: string }).code);
  }
  return undefined;
}

export function mapProviderErrorCode(code: string): string | undefined {
  switch (code) {
    case "AI_UNAVAILABLE":
      return "AI planning is temporarily unavailable. Please try again later.";
    case "AI_TIMEOUT":
      return "AI planning timed out. Please try again.";
    case "AI_RATE_LIMITED":
      return "AI planning is busy right now. Please wait a moment and retry.";
    case "AI_INVALID_RESPONSE":
      return "AI returned an invalid response. Please try again.";
    case "EMERGENCY_PROVIDER_UNAVAILABLE":
      return "Nearby emergency search is unavailable. Use official helplines if listed.";
    case "EMERGENCY_TIMEOUT":
      return "Emergency search timed out. Please try again.";
    case "EMERGENCY_RATE_LIMITED":
      return "Emergency search is rate-limited. Please try again shortly.";
    case "EMERGENCY_LOCATION_REQUIRED":
      return "Add destination coordinates to this trip to search nearby facilities.";
    case "WEATHER_UNAVAILABLE":
      return "Weather is temporarily unavailable.";
    case "WEATHER_LOCATION_REQUIRED":
      return "Add destination coordinates to this trip to load weather.";
    default:
      return undefined;
  }
}
