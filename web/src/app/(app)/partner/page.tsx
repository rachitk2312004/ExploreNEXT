"use client";

import Link from "next/link";
import { useAuthStore } from "@/store/auth-store";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";

export default function PartnerPage() {
  const user = useAuthStore((s) => s.user);
  const isPartner = user?.roles.includes("PARTNER");

  if (!isPartner) {
    return (
      <div className="mx-auto max-w-lg">
        <h1 className="font-display text-2xl font-semibold text-primary">Become a partner</h1>
        <p className="mt-2 text-text-secondary">
          List hotels, transport, and experiences on Explore Next. Complete onboarding to submit your application.
        </p>
        <Button asChild className="mt-6">
          <Link href="/partner/onboard">Start partner onboarding</Link>
        </Button>
      </div>
    );
  }

  return (
    <div>
      <h1 className="font-display text-2xl font-semibold text-primary">Partner</h1>
      <Card className="mt-6">
        <p className="text-text-secondary">
          Status: <span className="link-accent">{user?.partner?.status ?? "PENDING"}</span>
        </p>
        <p className="mt-2 text-text-primary">{user?.partner?.businessName}</p>
        <Link href="/partner/dashboard" className="mt-4 inline-block link-accent hover:text-accent">
          Open partner dashboard →
        </Link>
        <Link href="/partner/onboard" className="mt-2 block text-sm text-text-secondary hover:text-primary">
          Update application
        </Link>
      </Card>
    </div>
  );
}
