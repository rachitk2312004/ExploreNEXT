/** Clears auth cookie and session; caller supplies store clear + navigation. */
export function logout(clearSession: () => void, onDone?: () => void) {
  clearSession();
  if (typeof document !== "undefined") {
    document.cookie = "accessToken=; path=/; max-age=0; SameSite=Lax";
  }
  onDone?.();
}
