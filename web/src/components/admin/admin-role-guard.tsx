"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { useAuthStore } from "@/store/auth-store";

export function AdminRoleGuard({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const { user, isHydrated, hasRole } = useAuthStore();

  useEffect(() => {
    if (!isHydrated) return;
    if (!user) {
      router.replace("/login?redirect=/admin/analytics");
      return;
    }
    if (!hasRole("ADMIN")) {
      router.replace("/dashboard");
    }
  }, [isHydrated, user, hasRole, router]);

  if (!isHydrated || !user || !hasRole("ADMIN")) {
    return (
      <p className="text-text-secondary">Checking admin access…</p>
    );
  }

  return <>{children}</>;
}
