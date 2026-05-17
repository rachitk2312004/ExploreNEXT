"use client";

import { useEffect, useState } from "react";

interface ResendTimerProps {
  seconds?: number;
  onResend: () => void;
  resending?: boolean;
}

export function ResendTimer({ seconds = 60, onResend, resending }: ResendTimerProps) {
  const [left, setLeft] = useState(seconds);

  useEffect(() => {
    if (left <= 0) return;
    const t = setInterval(() => setLeft((s) => s - 1), 1000);
    return () => clearInterval(t);
  }, [left]);

  if (left > 0) {
    return (
      <p className="text-center text-sm text-text-secondary">
        Resend code in <span className="font-mono-data font-medium text-primary">{left}s</span>
      </p>
    );
  }

  return (
    <button
      type="button"
      onClick={() => {
        onResend();
        setLeft(seconds);
      }}
      disabled={resending}
      className="w-full text-center text-sm link-accent hover:underline disabled:opacity-50"
    >
      {resending ? "Sending…" : "Resend code"}
    </button>
  );
}
