"use client";

import { Star } from "lucide-react";
import { motion } from "framer-motion";
import { cn } from "@/lib/utils";

interface StarRatingInputProps {
  value: number;
  onChange: (v: number) => void;
  size?: "md" | "lg";
}

export function StarRatingInput({ value, onChange, size = "lg" }: StarRatingInputProps) {
  const icon = size === "lg" ? "h-10 w-10" : "h-7 w-7";

  return (
    <div className="flex justify-center gap-2">
      {[1, 2, 3, 4, 5].map((n) => (
        <button key={n} type="button" onClick={() => onChange(n)} className="p-1">
          <motion.div whileTap={{ scale: 1.15 }}>
            <Star
              className={cn(
                icon,
                "transition-colors",
                n <= value ? "fill-amber-400 text-amber-400" : "text-border"
              )}
            />
          </motion.div>
        </button>
      ))}
    </div>
  );
}
