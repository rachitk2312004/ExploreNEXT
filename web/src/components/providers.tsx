"use client";

import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { Toaster } from "sonner";
import { useAuthStore } from "@/store/auth-store";
import { setOnUnauthorized } from "@/lib/api/client";
import { useRouter } from "next/navigation";

export function Providers({ children }: { children: React.ReactNode }) {
  const [queryClient] = useState(
    () =>
      new QueryClient({
        defaultOptions: {
          queries: {
            retry: (count, err) => {
              const status = (err as { response?: { status?: number } })?.response?.status;
              if (status === 403 || status === 401) return false;
              return count < 2;
            },
          },
        },
      })
  );
  const router = useRouter();
  const clearSession = useAuthStore((s) => s.clearSession);
  const hydrate = useAuthStore((s) => s.hydrate);

  useEffect(() => {
    hydrate();
    setOnUnauthorized(() => {
      clearSession();
      router.push("/login");
    });
  }, [hydrate, clearSession, router]);

  return (
    <QueryClientProvider client={queryClient}>
      {children}
      <Toaster position="top-right" richColors theme="light" />
    </QueryClientProvider>
  );
}
