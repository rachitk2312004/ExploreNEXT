import axios, { type AxiosError, type InternalAxiosRequestConfig } from "axios";

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

export const apiClient = axios.create({
  baseURL: API_URL,
  headers: { "Content-Type": "application/json" },
  withCredentials: true,
});

let accessToken: string | null = null;
let refreshToken: string | null = null;
let onUnauthorized: (() => void) | null = null;

export function setTokens(access: string | null, refresh: string | null) {
  accessToken = access;
  refreshToken = refresh;
  if (typeof window !== "undefined") {
    if (access) localStorage.setItem("accessToken", access);
    else localStorage.removeItem("accessToken");
    if (refresh) localStorage.setItem("refreshToken", refresh);
    else localStorage.removeItem("refreshToken");
  }
}

export function loadTokensFromStorage() {
  if (typeof window === "undefined") return;
  accessToken = localStorage.getItem("accessToken");
  refreshToken = localStorage.getItem("refreshToken");
}

export function getAccessToken() {
  if (accessToken) return accessToken;
  if (typeof window !== "undefined") {
    const stored = localStorage.getItem("accessToken");
    if (stored) {
      accessToken = stored;
      return stored;
    }
  }
  return null;
}

export function getRefreshToken() {
  if (refreshToken) return refreshToken;
  if (typeof window !== "undefined") {
    const stored = localStorage.getItem("refreshToken");
    if (stored) {
      refreshToken = stored;
      return stored;
    }
  }
  return null;
}

export function setOnUnauthorized(cb: () => void) {
  onUnauthorized = cb;
}

const PUBLIC_AUTH_PATHS = [
  "/api/v1/auth/register",
  "/api/v1/auth/login",
  "/api/v1/auth/verify-email",
  "/api/v1/auth/resend-verification",
  "/api/v1/auth/forgot-password",
  "/api/v1/auth/reset-password",
  "/api/v1/auth/refresh",
  "/api/v1/auth/logout",
  "/api/v1/auth/oauth/exchange",
];

function isPublicAuthRequest(url?: string) {
  if (!url) return false;
  return PUBLIC_AUTH_PATHS.some((path) => url.includes(path));
}

apiClient.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  if (accessToken && !isPublicAuthRequest(config.url)) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

let isRefreshing = false;
let queue: Array<(token: string) => void> = [];

apiClient.interceptors.response.use(
  (res) => res,
  async (error: AxiosError) => {
    const original = error.config;
    if (!original || error.response?.status !== 401) {
      return Promise.reject(error);
    }
    if (!refreshToken || isPublicAuthRequest(original.url)) {
      setTokens(null, null);
      onUnauthorized?.();
      return Promise.reject(error);
    }
    if (original.url?.includes("/auth/refresh")) {
      onUnauthorized?.();
      return Promise.reject(error);
    }
    if (isRefreshing) {
      return new Promise((resolve) => {
        queue.push((token) => {
          original.headers.Authorization = `Bearer ${token}`;
          resolve(apiClient(original));
        });
      });
    }
    isRefreshing = true;
    try {
      const { data } = await axios.post(`${API_URL}/api/v1/auth/refresh`, {
        refreshToken,
      });
      const tokens = data.data;
      setTokens(tokens.accessToken, tokens.refreshToken);
      if (tokens.user) {
        const { useAuthStore } = await import("@/store/auth-store");
        useAuthStore.getState().setUser(tokens.user);
      }
      queue.forEach((cb) => cb(tokens.accessToken));
      queue = [];
      original.headers.Authorization = `Bearer ${tokens.accessToken}`;
      return apiClient(original);
    } catch {
      onUnauthorized?.();
      return Promise.reject(error);
    } finally {
      isRefreshing = false;
    }
  }
);

export { API_URL };
