"use client";

import { cn } from "@/lib/utils";

function scorePassword(pw: string): { score: number; label: string } {
  if (!pw) return { score: 0, label: "" };
  let s = 0;
  if (pw.length >= 8) s++;
  if (pw.length >= 12) s++;
  if (/[A-Z]/.test(pw)) s++;
  if (/[a-z]/.test(pw)) s++;
  if (/\d/.test(pw)) s++;
  if (/[@$!%*?&#^()_+\-=\\[\]{};':\"\\|,.<>/?]/.test(pw)) s++;
  const labels = ["Weak", "Fair", "Good", "Strong", "Excellent"];
  const idx = Math.min(Math.floor(s / 1.5), labels.length - 1);
  return { score: Math.min(s, 5), label: labels[idx] };
}

export function PasswordStrength({ password }: { password: string }) {
  const { score, label } = scorePassword(password);
  if (!password) return null;

  const colors = ["bg-danger", "bg-warning", "bg-warning", "bg-success", "bg-success"];

  return (
    <div className="mt-2 space-y-1.5">
      <div className="flex gap-1">
        {Array.from({ length: 5 }).map((_, i) => (
          <div
            key={i}
            className={cn(
              "h-1 flex-1 rounded-full transition-all duration-300",
              i < score ? colors[Math.min(score - 1, colors.length - 1)] : "bg-border"
            )}
          />
        ))}
      </div>
      <p className="text-xs text-text-secondary">
        Strength: <span className="font-medium text-primary">{label}</span>
      </p>
    </div>
  );
}
