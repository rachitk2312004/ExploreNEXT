/** Clears auth cookie and session after revoking the refresh token server-side. */
import { logout as apiLogout, logoutAll as apiLogoutAll } from "@/lib/api/auth";
import { getAccessToken, getRefreshToken } from "@/lib/api/client";

export async function logout(clearSession: () => void, onDone?: () => void) {
  const refresh = getRefreshToken();
  const access = getAccessToken();
  try {
    await apiLogout(refresh ?? undefined, access ?? undefined);
  } catch {
    // Best-effort: still clear local state if the access token expired.
  }
  clearSession();
  if (typeof document !== "undefined") {
    document.cookie = "accessToken=; path=/; max-age=0; SameSite=Lax";
  }
  onDone?.();
}

export async function logoutAllDevices(clearSession: () => void, onDone?: () => void) {
  try {
    await apiLogoutAll();
  } catch {
    /* best-effort */
  }
  clearSession();
  if (typeof document !== "undefined") {
    document.cookie = "accessToken=; path=/; max-age=0; SameSite=Lax";
  }
  onDone?.();
}
