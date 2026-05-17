"use client";

import { useEffect, Suspense } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { useAuthStore } from "@/store/auth-store";
import { toast } from "sonner";
import { getDefaultHomePath } from "@/lib/auth-routing";

function OAuthCallbackInner() {
  const params = useSearchParams();
  const router = useRouter();
  const setSession = useAuthStore((s) => s.setSession);

  useEffect(() => {
    const access = params.get("access_token");
    const refresh = params.get("refresh_token");
    const profileCompleted = params.get("profile_completed") === "true";
    const error = params.get("error");

    if (error) {
      toast.error(decodeURIComponent(error));
      router.replace("/login");
      return;
    }
    if (!access || !refresh) {
      toast.error("OAuth login failed");
      router.replace("/login");
      return;
    }
    document.cookie = `accessToken=${access}; path=/; max-age=900`;
    setSession(access, refresh, {
      id: "",
      fullName: "",
      email: "",
      emailVerified: true,
      profileCompleted,
      authProvider: "GOOGLE",
      requiresPhoneNumber: !profileCompleted,
      roles: ["USER"],
      subscriptionType: "FREE",
      subscriptionActive: true,
    });
    fetch(`${process.env.NEXT_PUBLIC_API_URL}/api/v1/users/me`, {
      headers: { Authorization: `Bearer ${access}` },
    })
      .then((r) => r.json())
      .then((res) => {
        if (res.data) {
          setSession(access, refresh, res.data);
          router.replace(getDefaultHomePath(res.data));
          return;
        }
        router.replace(profileCompleted ? "/dashboard" : "/profile/complete");
      })
      .catch(() => router.replace("/login"));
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
