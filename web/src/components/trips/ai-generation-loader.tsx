"use client";

import { useEffect, useState } from "react";
import { motion } from "framer-motion";
import { Sparkles } from "lucide-react";
import { AI_GENERATION_STEPS } from "@/lib/constants/trip-transport";

export function AiGenerationLoader({ active }: { active: boolean }) {
  const [stepIndex, setStepIndex] = useState(0);

  useEffect(() => {
    if (!active) {
      setStepIndex(0);
      return;
    }
    const t = setInterval(() => {
      setStepIndex((i) => (i + 1) % AI_GENERATION_STEPS.length);
    }, 1800);
    return () => clearInterval(t);
  }, [active]);

  if (!active) return null;

  return (
    <div className="fixed inset-0 z-[100] flex flex-col items-center justify-center bg-primary-dark/95 px-6 text-white">
      <motion.div
        animate={{ scale: [1, 1.08, 1], opacity: [0.8, 1, 0.8] }}
        transition={{ duration: 2, repeat: Infinity }}
        className="flex h-20 w-20 items-center justify-center rounded-full bg-accent/30"
      >
        <Sparkles className="h-10 w-10 text-accent" />
      </motion.div>
      <h2 className="mt-8 font-display text-2xl font-semibold">Building your trip</h2>
      <ul className="mt-8 w-full max-w-sm space-y-3">
        {AI_GENERATION_STEPS.map((msg, i) => (
          <li
            key={msg}
            className={`flex items-center gap-3 text-sm transition-opacity ${
              i <= stepIndex ? "opacity-100" : "opacity-30"
            }`}
          >
            <span
              className={`h-2 w-2 rounded-full ${
                i < stepIndex ? "bg-success" : i === stepIndex ? "bg-accent animate-pulse" : "bg-white/30"
              }`}
            />
            {msg}
          </li>
        ))}
      </ul>
    </div>
  );
}
