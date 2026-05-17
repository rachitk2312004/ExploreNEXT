"use client";

import { motion } from "framer-motion";
import { CheckCircle2, Mail, MessageCircle, Download, Share2 } from "lucide-react";
import { formatInr } from "@/lib/trips/format";
import { Button } from "@/components/ui/button";
import Link from "next/link";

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
        <div className="mt-4 flex flex-wrap gap-2 text-xs text-success">
          <span className="flex items-center gap-1 rounded-full bg-success/10 px-2 py-1">
            <Mail className="h-3 w-3" /> Email sent
          </span>
          <span className="flex items-center gap-1 rounded-full bg-success/10 px-2 py-1">
            <MessageCircle className="h-3 w-3" /> WhatsApp sent
          </span>
        </div>
      </div>
      <div className="mt-6 flex flex-wrap justify-center gap-3">
        <Button variant="outline" className="gap-2">
          <Download className="h-4 w-4" /> Download
        </Button>
        <Button variant="outline" className="gap-2">
          <Share2 className="h-4 w-4" /> Share
        </Button>
        <Link href="/bookings/history">
          <Button>My bookings</Button>
        </Link>
      </div>
    </div>
  );
}
