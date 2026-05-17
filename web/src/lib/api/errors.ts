import { isAxiosError } from "axios";
import type { ApiResponse } from "@/lib/types";

/** Human-readable message from auth/API error responses. */
export function getApiErrorMessage(error: unknown, fallback = "Something went wrong"): string {
  if (isAxiosError<ApiResponse<unknown>>(error)) {
    const body = error.response?.data;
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
