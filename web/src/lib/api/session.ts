import axios from "axios";
import { apiClient, getAccessToken, loadTokensFromStorage, setTokens } from "./client";
import type { User } from "@/lib/types";

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

/** Read access token from memory or localStorage (handles hydration race). */
export function getAccessTokenFresh(): string | null {
  const inMemory = getAccessToken();
  if (inMemory) return inMemory;
  if (typeof window === "undefined") return null;
  const stored = localStorage.getItem("accessToken");
  if (stored) {
    setTokens(stored, localStorage.getItem("refreshToken"));
    return stored;
  }
  return null;
}

function decodeJwtPayload(token: string): { exp?: number } | null {
  try {
    const part = token.split(".")[1];
    if (!part) return null;
    const json = atob(part.replace(/-/g, "+").replace(/_/g, "/"));
    return JSON.parse(json) as { exp?: number };
  } catch {
    return null;
  }
}

/** Refresh access token if missing or expiring within `skewSeconds`. */
export async function ensureAccessToken(skewSeconds = 120): Promise<string | null> {
  loadTokensFromStorage();
  const token = getAccessTokenFresh();
  if (token) {
    const payload = decodeJwtPayload(token);
    if (payload?.exp && payload.exp * 1000 > Date.now() + skewSeconds * 1000) {
      return token;
    }
  }

  const refresh =
    typeof window !== "undefined" ? localStorage.getItem("refreshToken") : null;
  if (!refresh) return token;

  const { data } = await axios.post(`${API_URL}/api/v1/auth/refresh`, { refreshToken: refresh });
  const tokens = data?.data;
  if (!tokens?.accessToken) return null;

  setTokens(tokens.accessToken, tokens.refreshToken ?? refresh);
  if (typeof document !== "undefined") {
    document.cookie = `accessToken=${tokens.accessToken}; path=/; max-age=${tokens.expiresIn ?? 900}; SameSite=Lax`;
  }
  return tokens.accessToken;
}

interface RefreshAuthPayload {
  accessToken: string;
  refreshToken?: string;
  expiresIn?: number;
  user?: User;
}

/** Force token refresh and return the latest user (roles/subscription from DB). */
export async function refreshAuthSession(): Promise<User | null> {
  loadTokensFromStorage();
  const refresh =
    typeof window !== "undefined" ? localStorage.getItem("refreshToken") : null;
  if (!refresh) return null;

  const { data } = await axios.post<{ data?: RefreshAuthPayload }>(
    `${API_URL}/api/v1/auth/refresh`,
    { refreshToken: refresh }
  );
  const tokens = data?.data;
  if (!tokens?.accessToken) return null;

  setTokens(tokens.accessToken, tokens.refreshToken ?? refresh);
  if (typeof document !== "undefined") {
    document.cookie = `accessToken=${tokens.accessToken}; path=/; max-age=${tokens.expiresIn ?? 900}; SameSite=Lax`;
  }
  return tokens.user ?? null;
}
