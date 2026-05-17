"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { motion, AnimatePresence } from "framer-motion";
import { Compass, MapPin, Star, Users } from "lucide-react";
import { CinematicBackground } from "./cinematic-background";
import { FloatingParticles } from "./floating-particles";
import { CINEMATIC_DESTINATIONS, TRAVEL_QUOTES } from "@/lib/design/destinations";

const STATS = [
  { label: "Destinations", value: "12K+", icon: MapPin },
  { label: "Happy travelers", value: "48K+", icon: Users },
  { label: "Avg. rating", value: "4.9", icon: Star },
];

export function AuthShowcase() {
  const [quoteIdx, setQuoteIdx] = useState(0);
  const [destIdx, setDestIdx] = useState(0);

  useEffect(() => {
    const q = setInterval(() => setQuoteIdx((i) => (i + 1) % TRAVEL_QUOTES.length), 6000);
    const d = setInterval(() => setDestIdx((i) => (i + 1) % CINEMATIC_DESTINATIONS.length), 5000);
    return () => {
      clearInterval(q);
      clearInterval(d);
    };
  }, []);

  const dest = CINEMATIC_DESTINATIONS[destIdx];
  const quote = TRAVEL_QUOTES[quoteIdx];

  return (
    <div className="relative hidden min-h-screen flex-col justify-between overflow-hidden p-10 lg:flex">
      <CinematicBackground />
      <FloatingParticles />

      <Link
        href="/"
        className="relative z-10 flex items-center gap-2.5 font-display text-xl font-bold text-white"
      >
        <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-[#D4A853] to-[#E8614D]">
          <Compass className="h-4 w-4 text-white" strokeWidth={2} />
        </div>
        Explore<span className="text-[#D4A853]">NEXT</span>
      </Link>

      <div className="relative z-10 flex flex-col gap-8">
        <AnimatePresence mode="wait">
          <motion.blockquote
            key={quote.text}
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -12 }}
            transition={{ duration: 0.5 }}
            className="max-w-lg"
          >
            <p className="font-display text-3xl font-medium leading-snug text-white/95">
              &ldquo;{quote.text}&rdquo;
            </p>
            <footer className="mt-4 text-sm text-[#D4A853]/80">— {quote.author}</footer>
          </motion.blockquote>
        </AnimatePresence>

        <div className="flex gap-6">
          {STATS.map((s, i) => (
            <motion.div
              key={s.label}
              initial={{ opacity: 0, y: 12 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 0.3 + i * 0.1 }}
              className="glass-frost rounded-2xl px-4 py-3"
            >
              <s.icon className="mb-1 h-4 w-4 text-[#D4A853]" />
              <p className="font-display text-xl font-bold text-white">{s.value}</p>
              <p className="text-xs text-white/60">{s.label}</p>
            </motion.div>
          ))}
        </div>

        <AnimatePresence mode="wait">
          <motion.div
            key={dest.title}
            initial={{ opacity: 0, x: -20 }}
            animate={{ opacity: 1, x: 0 }}
            exit={{ opacity: 0, x: 20 }}
            className="glass-frost flex max-w-sm items-center gap-4 rounded-2xl p-3 animate-float"
          >
            <div
              className="h-16 w-16 shrink-0 rounded-xl bg-cover bg-center"
              style={{ backgroundImage: `url(${dest.image})` }}
            />
            <div>
              <span className="text-xs font-semibold uppercase tracking-wider text-[#D4A853]">
                {dest.tag}
              </span>
              <p className="font-display text-lg font-semibold text-white">{dest.title}</p>
              <p className="text-sm text-white/60">{dest.country}</p>
            </div>
          </motion.div>
        </AnimatePresence>
      </div>

      <p className="relative z-10 font-mono-data text-xs tracking-widest text-white/40">
        Plan · Discover · Share · Explore
      </p>
    </div>
  );
}
