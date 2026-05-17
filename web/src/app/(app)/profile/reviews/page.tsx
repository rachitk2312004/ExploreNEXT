"use client";

import { MapPin, MessageSquare, Star } from "lucide-react";
import { ProfileEmptyState } from "@/components/profile/profile-empty-state";

export default function ProfileReviewsPage() {
  return (
    <section className="overflow-hidden rounded-[var(--radius-card)] bg-surface shadow-[var(--shadow-card)]">
      <div className="border-b border-border px-6 py-4">
        <h2 className="font-display text-xl font-semibold text-text-primary">My Reviews</h2>
        <p className="mt-0.5 text-sm text-text-secondary">Feedback you shared with fellow travelers</p>
      </div>
      <ProfileEmptyState
        icons={[Star, MapPin, MessageSquare]}
        title="No reviews yet"
        subtitle="Visit places and share your experience with fellow travelers."
        ctaLabel="Discover Places →"
        ctaHref="/explore"
      />
    </section>
  );
}
