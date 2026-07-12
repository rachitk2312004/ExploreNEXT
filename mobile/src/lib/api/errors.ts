import Toast from "react-native-toast-message";
import { router } from "expo-router";
import type { AxiosError } from "axios";

type ApiErrorBody = {
  errors?: { code?: string; message?: string };
  message?: string;
  data?: { code?: string };
};

/** Central PREMIUM_REQUIRED handling — never grant Premium client-side. */
export function handlePremiumRequired(error: unknown): boolean {
  const axiosErr = error as AxiosError<ApiErrorBody>;
  const body = axiosErr?.response?.data;
  const code =
    body?.errors?.code ||
    body?.data?.code ||
    (typeof body === "object" && body && "code" in body
      ? String((body as { code?: string }).code)
      : undefined);

  if (code !== "PREMIUM_REQUIRED" && axiosErr?.response?.status !== 403) {
    return false;
  }

  // Only treat as premium gate when code matches (avoid hijacking all 403s)
  if (code !== "PREMIUM_REQUIRED") {
    return false;
  }

  Toast.show({
    type: "info",
    text1: "Premium required",
    text2: body?.errors?.message || body?.message || "Upgrade to unlock this feature",
  });
  router.push("/subscription" as never);
  return true;
}

export function getApiErrorMessage(error: unknown, fallback = "Something went wrong"): string {
  const axiosErr = error as AxiosError<ApiErrorBody>;
  const code =
    axiosErr?.response?.data?.errors?.code ||
    (typeof axiosErr?.response?.data?.errors === "object" &&
    axiosErr?.response?.data?.errors &&
    "code" in axiosErr.response.data.errors
      ? String((axiosErr.response.data.errors as { code?: string }).code)
      : undefined);
  if (code) {
    const mapped = mapProviderErrorCode(code);
    if (mapped) return mapped;
  }
  return (
    axiosErr?.response?.data?.errors?.message ||
    axiosErr?.response?.data?.message ||
    (error instanceof Error ? error.message : fallback)
  );
}

function mapProviderErrorCode(code: string): string | undefined {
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
