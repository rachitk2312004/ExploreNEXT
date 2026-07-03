"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { getMyPlannerSessions, duplicatePlannerSession } from "@/lib/api/planner";
import { formatInr } from "@/lib/trips/format";
import { Button } from "@/components/ui/button";
import { toast } from "sonner";
import { Copy } from "lucide-react";

export default function PlannerTripsPage() {
  const { data, isLoading, refetch } = useQuery({
    queryKey: ["my-planner-sessions"],
    queryFn: () => getMyPlannerSessions(0, 30),
  });

  const sessions = data?.data?.content ?? [];

  async function handleDuplicate(id: string) {
    try {
      const dup = await duplicatePlannerSession(id);
      toast.success("Plan duplicated");
      if (dup.data?.id) {
        window.location.href = `/planner/results/${dup.data.id}`;
      } else {
        refetch();
      }
    } catch {
      toast.error("Duplicate failed");
    }
  }

  return (
    <div className="mx-auto max-w-3xl pb-16 pt-6">
      <Link href="/planner" className="text-sm link-accent">← New plan</Link>
      <h1 className="mt-4 font-display text-2xl font-bold text-primary">Saved AI plans</h1>
      <p className="mt-1 text-sm text-text-secondary">Your generated itineraries and chat sessions</p>

      {isLoading && <p className="mt-8 text-text-secondary">Loading…</p>}

      <ul className="mt-8 space-y-3">
        {sessions.map((s) => (
          <li key={s.id} className="rounded-xl border border-border bg-surface/50 px-4 py-4">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <Link href={`/planner/results/${s.id}`} className="font-medium text-primary hover:underline">
                  {s.intent?.destination ?? s.rawPrompt.slice(0, 60)}
                </Link>
                <p className="mt-1 text-xs text-text-secondary line-clamp-2">{s.rawPrompt}</p>
                <p className="mt-1 text-xs text-text-muted">
                  {s.status} · {new Date(s.createdAt).toLocaleDateString()}
                  {s.intent?.budget ? ` · ${formatInr(s.intent.budget)}` : ""}
                </p>
              </div>
              <div className="flex gap-2">
                <Button asChild size="sm" variant="outline">
                  <Link href={`/planner/chat?id=${s.id}`}>Chat</Link>
                </Button>
                <Button size="sm" variant="ghost" onClick={() => handleDuplicate(s.id)}>
                  <Copy className="h-4 w-4" />
                </Button>
              </div>
            </div>
          </li>
        ))}
        {!isLoading && !sessions.length && (
          <li className="text-sm text-text-secondary">No saved plans yet. <Link href="/planner" className="link-accent">Create one</Link></li>
        )}
      </ul>
    </div>
  );
}
