import type { AxiosInstance, InternalAxiosRequestConfig } from "axios";
import { ensureAccessToken, getAccessTokenFresh } from "./session";

type RetryConfig = InternalAxiosRequestConfig & { _retry?: boolean };

/** Mirror auth tokens on satellite service axios instances (trip, place, booking, …). */
export function attachAuthInterceptors(instance: AxiosInstance) {
  instance.interceptors.request.use(async (config) => {
    const token = await ensureAccessToken(60);
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  });

  instance.interceptors.response.use(
    (res) => res,
    async (error) => {
      const original = error.config as RetryConfig | undefined;
      if (!original || original._retry) {
        return Promise.reject(error);
      }

      const status = (error as { response?: { status?: number } }).response?.status;
      if (status !== 401 && status !== 403) {
        return Promise.reject(error);
      }

      original._retry = true;
      try {
        const token = await ensureAccessToken(0);
        if (!token) return Promise.reject(error);
        original.headers.Authorization = `Bearer ${token}`;
        return instance(original);
      } catch {
        return Promise.reject(error);
      }
    }
  );
}
