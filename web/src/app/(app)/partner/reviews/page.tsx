"use client";

import { useState } from "react";
import Link from "next/link";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { listPartnerReviews, replyToPartnerReview } from "@/lib/api/partner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { Star } from "lucide-react";

export default function PartnerReviewsPage() {
  const queryClient = useQueryClient();
  const [replyingTo, setReplyingTo] = useState<string | null>(null);
  const [replyText, setReplyText] = useState("");
  const [apiError, setApiError] = useState<string | null>(null);

  const { data, isLoading, isError } = useQuery({
    queryKey: ["partner-reviews"],
    queryFn: () => listPartnerReviews({ limit: 50 }),
  });

  const replyMutation = useMutation({
    mutationFn: ({ id, reply }: { id: string; reply: string }) => replyToPartnerReview(id, reply),
    onSuccess: () => {
      setReplyingTo(null);
      setReplyText("");
      setApiError(null);
      void queryClient.invalidateQueries({ queryKey: ["partner-reviews"] });
    },
    onError: (e: unknown) => setApiError(getApiErrorMessage(e, "Failed to post reply")),
  });

  const reviews = data?.data?.content ?? [];

  return (
    <div className="mx-auto max-w-3xl pb-10">
      <Link href="/partner/dashboard" className="text-sm link-accent">
        ← Dashboard
      </Link>
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Reviews</h1>
      {isLoading && <p className="mt-8 text-text-secondary">Loading reviews…</p>}
      {isError && <p className="mt-8 text-danger">Failed to load reviews.</p>}
      <ul className="mt-8 space-y-4">
        {reviews.map((r) => (
          <li key={r.id} className="rounded-xl border border-border bg-surface/50 p-4">
            <div className="flex items-start justify-between gap-4">
              <div>
                <p className="font-semibold text-primary">{r.guestName}</p>
                <p className="text-xs text-text-secondary">{r.listingName}</p>
              </div>
              <span className="flex items-center gap-1 text-sm text-amber-400">
                <Star className="h-4 w-4 fill-current" />
                {r.rating}
              </span>
            </div>
            {r.title && <p className="mt-2 font-medium text-primary">{r.title}</p>}
            {r.comment && <p className="mt-1 text-sm text-text-secondary">{r.comment}</p>}
            <p className="mt-2 text-xs text-text-muted">{new Date(r.createdAt).toLocaleDateString()}</p>
            {r.partnerReply ? (
              <div className="mt-3 rounded-lg bg-primary/5 p-3 text-sm">
                <p className="text-xs font-medium text-orange-400">Your reply</p>
                <p className="mt-1 text-text-secondary">{r.partnerReply}</p>
              </div>
            ) : replyingTo === r.id ? (
              <div className="mt-3 space-y-2">
                <Input value={replyText} onChange={(e) => setReplyText(e.target.value)} placeholder="Write a reply…" />
                {apiError && <p className="text-xs text-danger">{apiError}</p>}
                <div className="flex gap-2">
                  <Button
                    size="sm"
                    disabled={replyMutation.isPending || !replyText.trim()}
                    onClick={() => replyMutation.mutate({ id: r.id, reply: replyText })}
                  >
                    Post reply
                  </Button>
                  <Button size="sm" variant="ghost" onClick={() => setReplyingTo(null)}>
                    Cancel
                  </Button>
                </div>
              </div>
            ) : (
              <Button size="sm" variant="outline" className="mt-3" onClick={() => setReplyingTo(r.id)}>
                Reply
              </Button>
            )}
          </li>
        ))}
      </ul>
      {!isLoading && reviews.length === 0 && (
        <p className="mt-12 text-center text-text-secondary">No reviews yet.</p>
      )}
    </div>
  );
}
