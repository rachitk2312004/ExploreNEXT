"use client";

import { ProfileShell } from "@/components/profile/profile-shell";
import { HomeHub } from "@/components/home/home-hub";

export default function DashboardPage() {
  return (
    <ProfileShell>
      <HomeHub />
    </ProfileShell>
  );
}
