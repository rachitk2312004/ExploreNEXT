"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { getPlannerSession, exportPlannerHtml } from "@/lib/api/planner";
import { PlannerBudgetCards } from "@/components/planner/budget-cards";
import { PlannerRecommendationCards } from "@/components/planner/recommendation-cards";
import { PlannerTripTimeline } from "@/components/planner/trip-timeline";
import { PlannerChatPanel } from "@/components/planner/chat-panel";
import { formatInr } from "@/lib/trips/format";
import { Button } from "@/components/ui/button";
import { Download, Share2, MapPin } from "lucide-react";
import { toast } from "sonner";

export default function PlannerResultsPage() {
  const params = useParams();
  const sessionId = params.id as string;

  const { data, isLoading, refetch } = useQuery({
    queryKey: ["planner-session", sessionId],
    queryFn: () => getPlannerSession(sessionId),
    enabled: !!sessionId,
  });

  const session = data?.data;

  async function handleExport() {
    try {
      const html = await exportPlannerHtml(sessionId);
      const w = window.open("", "_blank");
      if (w) {
        w.document.write(html);
        w.document.title = session?.intent?.destination ?? "Trip Plan";
      }
    } catch {
      toast.error("Export failed");
    }
  }

  function handleShare() {
    if (!session?.shareToken) {
      toast.error("Share link not available");
      return;
    }
    const url = `${window.location.origin}/planner/shared/${session.shareToken}`;
    navigator.clipboard.writeText(url);
    toast.success("Share link copied");
  }

  if (isLoading) return <p className="p-10 text-text-secondary">Building your itinerary…</p>;
  if (!session) return <p className="p-10 text-danger">Plan not found</p>;

  const intent = session.intent;

  return (
    <div className="mx-auto max-w-5xl pb-16 pt-6">
      <Link href="/planner" className="text-sm link-accent">← New plan</Link>

      <header className="mt-4 flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-bold text-primary">
            {intent?.destination ?? "Your trip"}
          </h1>
          <p className="mt-1 flex items-center gap-1 text-sm text-text-secondary">
            <MapPin className="h-3.5 w-3.5" />
            {intent?.durationDays} days · {intent?.groupSize} travelers
            {intent?.budget ? ` · Budget ${formatInr(intent.budget)}` : ""}
          </p>
        </div>
        <div className="flex gap-2">
          <Button variant="outline" size="sm" onClick={handleExport}>
            <Download className="mr-1.5 h-4 w-4" /> Export
          </Button>
          <Button variant="outline" size="sm" onClick={handleShare}>
            <Share2 className="mr-1.5 h-4 w-4" /> Share
          </Button>
          {session.tripId && (
            <Button asChild size="sm">
              <Link href={`/trips/${session.tripId}`}>Open trip</Link>
            </Button>
          )}
        </div>
      </header>

      {session.budget && (
        <section className="mt-8">
          <h2 className="mb-4 font-display text-lg font-semibold text-primary">Budget breakdown</h2>
          <PlannerBudgetCards budget={session.budget} />
        </section>
      )}

      {session.recommendations && session.recommendations.length > 0 && (
        <section className="mt-10">
          <h2 className="mb-4 font-display text-lg font-semibold text-primary">Recommendations</h2>
          <PlannerRecommendationCards items={session.recommendations} />
        </section>
      )}

      {session.itinerary && session.itinerary.length > 0 && (
        <section className="mt-10">
          <h2 className="mb-4 font-display text-lg font-semibold text-primary">Itinerary</h2>
          <PlannerTripTimeline days={session.itinerary} />
        </section>
      )}

      <section className="mt-10">
        <h2 className="mb-4 font-display text-lg font-semibold text-primary">Refine your plan</h2>
        <PlannerChatPanel sessionId={sessionId} onUpdated={() => refetch()} />
      </section>
    </div>
  );
}
