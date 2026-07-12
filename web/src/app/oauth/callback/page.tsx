"use client";

import { useEffect, Suspense, useRef } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { useAuthStore } from "@/store/auth-store";
import { toast } from "sonner";
import { getDefaultHomePath } from "@/lib/auth-routing";
import { exchangeOAuthCode } from "@/lib/api/auth";

function OAuthCallbackInner() {
  const params = useSearchParams();
  const router = useRouter();
  const setSession = useAuthStore((s) => s.setSession);
  const started = useRef(false);

  useEffect(() => {
    if (started.current) return;
    started.current = true;

    const error = params.get("error");
    const code = params.get("code");

    // Drop sensitive query params from the address bar as soon as we read them.
    if (typeof window !== "undefined") {
      window.history.replaceState({}, "", "/oauth/callback");
    }

    if (error) {
      toast.error(decodeURIComponent(error));
      router.replace("/login");
      return;
    }
    if (!code) {
      toast.error("OAuth login failed");
      router.replace("/login");
      return;
    }

    exchangeOAuthCode(code)
      .then((res) => {
        const data = res.data;
        if (!data?.accessToken || !data?.refreshToken) {
          throw new Error("Missing tokens");
        }
        document.cookie = `accessToken=${data.accessToken}; path=/; max-age=900; SameSite=Lax`;
        setSession(data.accessToken, data.refreshToken, data.user);
        router.replace(getDefaultHomePath(data.user));
      })
      .catch(() => {
        toast.error("OAuth login failed");
        router.replace("/login");
      });
  }, [params, router, setSession]);

  return (
    <div className="page-shell flex min-h-screen items-center justify-center text-text-secondary">
      Completing sign in...
    </div>
  );
}

export default function OAuthCallbackPage() {
  return (
    <Suspense fallback={<div className="page-shell min-h-screen" />}>
      <OAuthCallbackInner />
    </Suspense>
  );
}
