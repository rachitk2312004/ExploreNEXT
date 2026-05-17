"use client";

import { cn } from "@/lib/utils";

interface RememberToggleProps {
  checked: boolean;
  onChange: (v: boolean) => void;
}

export function RememberToggle({ checked, onChange }: RememberToggleProps) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      onClick={() => onChange(!checked)}
      className="flex items-center gap-2.5 text-sm text-text-secondary"
    >
      <span
        className={cn(
          "relative h-5 w-9 rounded-full transition-colors duration-[250ms]",
          checked ? "bg-primary" : "bg-border"
        )}
      >
        <span
          className={cn(
            "absolute top-0.5 left-0.5 h-4 w-4 rounded-full bg-white shadow transition-transform duration-[250ms]",
            checked && "translate-x-4"
          )}
        />
      </span>
      Remember me
    </button>
  );
}
