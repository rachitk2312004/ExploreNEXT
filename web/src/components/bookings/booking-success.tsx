"use client";

import { motion } from "framer-motion";
import { CheckCircle2, Share2 } from "lucide-react";
import { formatInr } from "@/lib/trips/format";
import { Button } from "@/components/ui/button";
import Link from "next/link";
import { toast } from "sonner";

export function BookingSuccessScreen({
  bookingId,
  title,
  amount,
  dates,
}: {
  bookingId: string;
  title: string;
  amount: number;
  dates: string;
}) {
  const share = async () => {
    const url = typeof window !== "undefined" ? `${window.location.origin}/bookings/history` : "";
    const text = `ExploreNEXT booking ${bookingId.slice(0, 8).toUpperCase()}: ${title}`;
    try {
      if (navigator.share) {
        await navigator.share({ title: "ExploreNEXT booking", text, url });
      } else {
        await navigator.clipboard.writeText(`${text}\n${url}`);
        toast.success("Booking details copied");
      }
    } catch {
      /* user cancelled */
    }
  };

  return (
    <div className="mx-auto max-w-lg px-4 py-16 text-center">
      <motion.div
        initial={{ scale: 0.8, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        className="mx-auto flex h-20 w-20 items-center justify-center rounded-full bg-success/15"
      >
        <CheckCircle2 className="h-12 w-12 text-success" />
      </motion.div>
      <h1 className="mt-6 font-display text-3xl font-semibold text-primary">Booking confirmed!</h1>
      <p className="mt-2 text-text-secondary">Your adventure is locked in</p>
      <div className="card-tactile mt-8 p-6 text-left">
        <p className="text-xs text-text-secondary">Booking ID</p>
        <p className="font-mono-data text-sm text-primary">{bookingId.slice(0, 8).toUpperCase()}</p>
        <p className="mt-4 font-semibold text-primary">{title}</p>
        <p className="text-sm text-text-secondary">{dates}</p>
        <p className="mt-2 font-mono-data text-xl font-semibold text-primary">{formatInr(amount)}</p>
      </div>
      <div className="mt-6 flex flex-wrap justify-center gap-3">
        <Button variant="outline" className="gap-2" type="button" onClick={() => void share()}>
          <Share2 className="h-4 w-4" /> Share
        </Button>
        <Link href="/bookings/history">
          <Button>My bookings</Button>
        </Link>
      </div>
    </div>
  );
}
