import axios, { type AxiosInstance, type InternalAxiosRequestConfig } from "axios";
import * as SecureStore from "expo-secure-store";
import { refreshAccessToken } from "./api/refresh";

const API_URL = process.env.EXPO_PUBLIC_API_URL ?? "http://localhost:8080";

export const api = axios.create({ baseURL: API_URL, headers: { "Content-Type": "application/json" } });

async function attachAuth(config: InternalAxiosRequestConfig) {
  const token = await SecureStore.getItemAsync("accessToken");
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
}

api.interceptors.request.use(attachAuth);

export function createAuthenticatedClient(baseURL: string): AxiosInstance {
  const client = axios.create({ baseURL, headers: { "Content-Type": "application/json" } });
  client.interceptors.request.use(attachAuth);
  client.interceptors.response.use(
    (r) => r,
    async (error) => {
      const original = error.config as InternalAxiosRequestConfig & { _retry?: boolean };
      if (error.response?.status === 401 && !original._retry) {
        original._retry = true;
        const token = await refreshAccessToken();
        if (token) {
          original.headers.Authorization = `Bearer ${token}`;
          return client(original);
        }
      }
      return Promise.reject(error);
    }
  );
  return client;
}

api.interceptors.response.use(
  (r) => r,
  async (error) => {
    const original = error.config as InternalAxiosRequestConfig & { _retry?: boolean };
    if (error.response?.status === 401 && !original._retry) {
      original._retry = true;
      const token = await refreshAccessToken();
      if (token) {
        original.headers.Authorization = `Bearer ${token}`;
        return api(original);
      }
    }
    return Promise.reject(error);
  }
);

export async function saveTokens(access: string, refresh: string) {
  await SecureStore.setItemAsync("accessToken", access);
  await SecureStore.setItemAsync("refreshToken", refresh);
}

export async function clearTokens() {
  await SecureStore.deleteItemAsync("accessToken");
  await SecureStore.deleteItemAsync("refreshToken");
}

export async function getAccessToken() {
  return SecureStore.getItemAsync("accessToken");
}

export async function login(email: string, password: string) {
  const { data } = await api.post("/api/v1/auth/login", { email, password });
  return data;
}

export async function googleAuth(idToken: string, rememberMe = true) {
  const { data } = await api.post("/api/v1/auth/oauth/google", { idToken, rememberMe });
  return data;
}

export async function getMe() {
  const { data } = await api.get("/api/v1/users/me");
  return data;
}
