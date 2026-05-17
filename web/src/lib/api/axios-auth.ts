import type { AxiosInstance, AxiosError } from "axios";

/** Attach response handler so 403 does not crash the Next.js runtime overlay. */
export function attachForbiddenHandler(client: AxiosInstance) {
  client.interceptors.response.use(
    (res) => res,
    (error: AxiosError) => {
      if (error.response?.status === 403) {
        const msg =
          (error.response.data as { message?: string })?.message ??
          "You do not have permission for this action.";
        return Promise.reject(new Error(msg));
      }
      return Promise.reject(error);
    }
  );
}
