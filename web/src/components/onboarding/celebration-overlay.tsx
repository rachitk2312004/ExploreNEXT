"use client";

import { motion } from "framer-motion";
import { SuccessCheckmark } from "@/components/auth/success-checkmark";

const PARTICLES = Array.from({ length: 24 }, (_, i) => ({
  id: i,
  x: (i * 17) % 100,
  delay: (i % 6) * 0.08,
  color: i % 3 === 0 ? "var(--accent)" : i % 3 === 1 ? "var(--primary)" : "var(--success)",
}));

export function CelebrationOverlay({ onDone }: { onDone: () => void }) {
  return (
    <motion.div
      className="fixed inset-0 z-[100] flex items-center justify-center bg-background/95 backdrop-blur-sm"
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
    >
      {PARTICLES.map((p) => (
        <motion.span
          key={p.id}
          className="pointer-events-none absolute h-2 w-2 rounded-sm"
          style={{ left: `${p.x}%`, top: "40%", background: p.color }}
          initial={{ y: 0, opacity: 1, rotate: 0 }}
          animate={{ y: [0, -120, 280], opacity: [1, 1, 0], rotate: [0, 180, 360] }}
          transition={{ duration: 1.8, delay: p.delay, ease: "easeOut" }}
        />
      ))}
      <motion.div
        initial={{ scale: 0.9, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        transition={{ delay: 0.3 }}
        onAnimationComplete={() => setTimeout(onDone, 2200)}
      >
        <SuccessCheckmark message="You're all set!" />
        <p className="-mt-2 text-center text-sm text-text-secondary">Your profile is ready for adventure</p>
      </motion.div>
    </motion.div>
  );
}
