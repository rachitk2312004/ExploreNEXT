"use client";

import { useParams } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { getSharedPlan } from "@/lib/api/planner";
import { PlannerBudgetCards } from "@/components/planner/budget-cards";
import { PlannerTripTimeline } from "@/components/planner/trip-timeline";
import { PlannerRecommendationCards } from "@/components/planner/recommendation-cards";

export default function SharedPlannerPage() {
  const params = useParams();
  const token = params.token as string;

  const { data, isLoading } = useQuery({
    queryKey: ["shared-plan", token],
    queryFn: () => getSharedPlan(token),
    enabled: !!token,
  });

  const session = data?.data;

  if (isLoading) return <p className="p-10 text-center text-text-secondary">Loading shared plan…</p>;
  if (!session) return <p className="p-10 text-center text-danger">Plan not found or link expired</p>;

  return (
    <div className="mx-auto max-w-4xl px-4 py-10">
      <p className="text-center text-xs uppercase tracking-widest text-text-muted">Shared itinerary</p>
      <h1 className="mt-2 text-center font-display text-3xl font-bold text-primary">
        {session.intent?.destination ?? "Trip plan"}
      </h1>
      <p className="mt-2 text-center text-sm text-text-secondary">{session.rawPrompt}</p>

      {session.budget && (
        <section className="mt-10">
          <PlannerBudgetCards budget={session.budget} />
        </section>
      )}
      {session.recommendations && session.recommendations.length > 0 && (
        <section className="mt-10">
          <PlannerRecommendationCards items={session.recommendations} />
        </section>
      )}
      {session.itinerary && (
        <section className="mt-10">
          <PlannerTripTimeline days={session.itinerary} />
        </section>
      )}
    </div>
  );
}
