"use client";

import { usePathname } from "next/navigation";
import { ProfileShell } from "@/components/profile/profile-shell";

export default function ProfileLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  if (pathname?.endsWith("/complete")) {
    return <>{children}</>;
  }
  return <ProfileShell>{children}</ProfileShell>;
}
