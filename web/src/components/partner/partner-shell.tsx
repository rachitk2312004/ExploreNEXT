"use client";

// The partner sidebar is now handled by AppShell when pathname starts with /partner.
// This component is kept as a thin wrapper so the partner layout file still compiles.
export function PartnerShell({ children }: { children: React.ReactNode }) {
  return <>{children}</>;
}
