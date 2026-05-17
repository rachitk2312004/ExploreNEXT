"use client";

import Link from "next/link";
import { Map, Lock } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useAuthStore } from "@/store/auth-store";
import { isPremiumUser } from "@/lib/premium";

export function PlacesEmptyState() {
  const user = useAuthStore((s) => s.user);
  const premium = isPremiumUser(user);

  return (
    <div className="flex flex-col items-center rounded-[14px] border border-dashed border-border bg-surface px-8 py-16 text-center">
      <Map className="h-16 w-16 text-primary/20" strokeWidth={1} />
      <h3 className="mt-6 font-display text-xl font-semibold text-primary">No places found</h3>
      <p className="mt-2 max-w-sm text-sm text-text-secondary">
        {premium
          ? "Be the first to add one in this area—we'd love to feature your hidden gem."
          : "Upgrade to Premium to suggest places for others to discover."}
      </p>
      {premium ? (
        <Link href="/places/submit" className="mt-8">
          <Button>Suggest a Place</Button>
        </Link>
      ) : (
        <Link href="/subscription" className="mt-8 inline-flex items-center gap-2">
          <Button>
            <Lock className="mr-2 h-4 w-4" />
            Unlock with Premium
          </Button>
        </Link>
      )}
    </div>
  );
}
