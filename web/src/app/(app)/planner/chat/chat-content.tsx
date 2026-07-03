"use client";

import { useSearchParams, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import Link from "next/link";
import { getPlannerSession } from "@/lib/api/planner";
import { PlannerChatPanel } from "@/components/planner/chat-panel";

export default function PlannerChatContent() {
  const searchParams = useSearchParams();
  const router = useRouter();
  const sessionId = searchParams.get("id");
  const [title, setTitle] = useState("Trip chat");

  useEffect(() => {
    if (!sessionId) return;
    getPlannerSession(sessionId).then((r) => {
      setTitle(r.data?.intent?.destination ?? "Trip chat");
    });
  }, [sessionId]);

  if (!sessionId) {
    return (
      <div className="mx-auto max-w-2xl p-10 text-center">
        <p className="text-text-secondary">No session selected.</p>
        <Link href="/planner/trips" className="mt-4 inline-block link-accent">View saved plans</Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-2xl pb-16 pt-6">
      <Link href={`/planner/results/${sessionId}`} className="text-sm link-accent">← Back to plan</Link>
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Chat — {title}</h1>
      <div className="mt-8">
        <PlannerChatPanel
          sessionId={sessionId}
          onUpdated={() => router.push(`/planner/results/${sessionId}`)}
        />
      </div>
    </div>
  );
}
