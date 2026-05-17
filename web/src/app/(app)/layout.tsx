"use client";

import { usePathname } from "next/navigation";
import { AppShell } from "@/components/layout/app-shell";
import { PartnerRouteGuard } from "@/components/auth/partner-route-guard";

export default function AppLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  if (pathname?.startsWith("/admin")) {
    return <>{children}</>;
  }
  return (
    <PartnerRouteGuard>
      <AppShell>{children}</AppShell>
    </PartnerRouteGuard>
  );
}
