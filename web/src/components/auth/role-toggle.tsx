"use client";

import { cn } from "@/lib/utils";
import { Backpack, Store } from "lucide-react";
import type { RegistrationRole } from "@/lib/types";

interface RoleToggleProps {
  value: RegistrationRole;
  onChange: (role: RegistrationRole) => void;
}

export function RoleToggle({ value, onChange }: RoleToggleProps) {
  return (
    <div className="grid grid-cols-2 gap-2 rounded-[14px] border border-border bg-background p-1">
      <button
        type="button"
        onClick={() => onChange("USER")}
        className={cn(
          "flex flex-col items-center gap-1.5 rounded-[12px] px-3 py-3 text-sm font-medium transition-all duration-[250ms]",
          value === "USER"
            ? "bg-primary text-white shadow-md"
            : "text-text-secondary hover:text-primary"
        )}
      >
        <Backpack className="h-5 w-5" strokeWidth={1.75} />
        I&apos;m a Traveler
      </button>
      <button
        type="button"
        onClick={() => onChange("PARTNER")}
        className={cn(
          "flex flex-col items-center gap-1.5 rounded-[12px] px-3 py-3 text-sm font-medium transition-all duration-[250ms]",
          value === "PARTNER"
            ? "bg-accent text-white shadow-md shadow-accent/25"
            : "text-text-secondary hover:text-primary"
        )}
      >
        <Store className="h-5 w-5" strokeWidth={1.75} />
        I&apos;m a Partner
      </button>
    </div>
  );
}
