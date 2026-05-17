"use client";

import { motion } from "framer-motion";
import { MapPin } from "lucide-react";

export function LiveTripsCard() {
  return (
    <motion.div
      initial={{ opacity: 0, y: 20 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ delay: 0.6, duration: 0.5 }}
      className="glass-frost absolute bottom-24 right-4 z-20 hidden max-w-[240px] p-4 lg:block xl:right-12"
    >
      <div className="flex items-start gap-3">
        <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-accent/20">
          <MapPin className="h-4 w-4 text-accent" />
        </span>
        <div>
          <p className="font-mono-data text-2xl font-semibold text-white">3</p>
          <p className="text-sm leading-snug text-white/85">trips planned in the last hour</p>
        </div>
      </div>
      <div className="mt-3 flex gap-1">
        {[0, 1, 2].map((i) => (
          <motion.span
            key={i}
            className="h-1 flex-1 rounded-full bg-accent/60"
            animate={{ opacity: [0.4, 1, 0.4] }}
            transition={{ duration: 1.5, repeat: Infinity, delay: i * 0.2 }}
          />
        ))}
      </div>
    </motion.div>
  );
}
