"use client";

import { useEffect, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { CINEMATIC_DESTINATIONS } from "@/lib/design/destinations";

export function CinematicBackground({ intervalMs = 8000 }: { intervalMs?: number }) {
  const [index, setIndex] = useState(0);

  useEffect(() => {
    const id = setInterval(() => {
      setIndex((i) => (i + 1) % CINEMATIC_DESTINATIONS.length);
    }, intervalMs);
    return () => clearInterval(id);
  }, [intervalMs]);

  const dest = CINEMATIC_DESTINATIONS[index];

  return (
    <div className="absolute inset-0 overflow-hidden">
      <AnimatePresence mode="wait">
        <motion.div
          key={dest.image}
          initial={{ opacity: 0, scale: 1.08 }}
          animate={{ opacity: 1, scale: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 1.4, ease: "easeOut" }}
          className="absolute inset-0 bg-cover bg-center"
          style={{ backgroundImage: `url(${dest.image})` }}
        />
      </AnimatePresence>
      <div className="absolute inset-0 bg-gradient-to-br from-[#0a1628]/95 via-[#0f2847]/85 to-[#1a0f0a]/90" />
      <motion.div
        className="absolute inset-0 opacity-40"
        style={{
          background:
            "radial-gradient(ellipse 80% 50% at 20% 40%, rgba(34,211,238,0.25), transparent 50%), radial-gradient(ellipse 60% 40% at 80% 20%, rgba(251,146,60,0.3), transparent 45%)",
        }}
        animate={{ opacity: [0.3, 0.5, 0.3] }}
        transition={{ duration: 6, repeat: Infinity, ease: "easeInOut" }}
      />
      <div className="noise-overlay pointer-events-none absolute inset-0 opacity-[0.04]" />
    </div>
  );
}
