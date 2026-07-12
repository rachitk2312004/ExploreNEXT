import * as SecureStore from "expo-secure-store";
import axios from "axios";
import { saveTokens } from "../api";
import type { User } from "../../store/auth";

const API_URL = process.env.EXPO_PUBLIC_API_URL ?? "http://localhost:8080";

let refreshing: Promise<string | null> | null = null;

export async function refreshAccessToken(): Promise<string | null> {
  if (refreshing) return refreshing;
  refreshing = (async () => {
    try {
      const refreshToken = await SecureStore.getItemAsync("refreshToken");
      if (!refreshToken) return null;
      const { data } = await axios.post(`${API_URL}/api/v1/auth/refresh`, { refreshToken });
      const tokens = data?.data;
      if (tokens?.accessToken && tokens?.refreshToken) {
        await saveTokens(tokens.accessToken, tokens.refreshToken);
        return tokens.accessToken as string;
      }
      return null;
    } catch {
      return null;
    } finally {
      refreshing = null;
    }
  })();
  return refreshing;
}

/** Force refresh and return latest user (roles/subscription from DB). */
export async function refreshAuthSession(): Promise<User | null> {
  const refreshToken = await SecureStore.getItemAsync("refreshToken");
  if (!refreshToken) return null;
  try {
    const { data } = await axios.post(`${API_URL}/api/v1/auth/refresh`, { refreshToken });
    const tokens = data?.data;
    if (!tokens?.accessToken) return null;
    await saveTokens(tokens.accessToken, tokens.refreshToken ?? refreshToken);
    return (tokens.user as User) ?? null;
  } catch {
    return null;
  }
}
