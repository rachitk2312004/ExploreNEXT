"use client";

import { motion } from "framer-motion";

export function SuccessCheckmark({ message = "Success!" }: { message?: string }) {
  return (
    <div className="flex flex-col items-center py-8">
      <svg width="80" height="80" viewBox="0 0 80 80" className="text-success">
        <motion.circle
          cx="40"
          cy="40"
          r="36"
          fill="none"
          stroke="currentColor"
          strokeWidth="3"
          strokeOpacity={0.2}
          initial={{ pathLength: 0 }}
          animate={{ pathLength: 1 }}
          transition={{ duration: 0.4 }}
        />
        <motion.path
          d="M24 42 L36 54 L58 28"
          fill="none"
          stroke="currentColor"
          strokeWidth="4"
          strokeLinecap="round"
          strokeLinejoin="round"
          initial={{ pathLength: 0 }}
          animate={{ pathLength: 1 }}
          transition={{ duration: 0.5, delay: 0.2, ease: "easeOut" }}
        />
      </svg>
      <p className="mt-4 font-display text-xl font-semibold text-primary">{message}</p>
    </div>
  );
}
