"use client";

import { usePathname } from "next/navigation";
import { PartnerShell } from "@/components/partner/partner-shell";
import { PartnerRoleGuard } from "@/components/partner/partner-role-guard";

export default function PartnerSectionLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const isOnboarding = pathname?.startsWith("/partner/onboard");

  if (isOnboarding) {
    return <>{children}</>;
  }

  return (
    <PartnerRoleGuard>
      <PartnerShell>{children}</PartnerShell>
    </PartnerRoleGuard>
  );
}
