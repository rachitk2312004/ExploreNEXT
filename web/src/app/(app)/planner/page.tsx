"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { Sparkles, ArrowRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import { createPlannerSession, planSession, EXAMPLE_PROMPTS } from "@/lib/api/planner";
import { AiGenerationLoader } from "@/components/trips/ai-generation-loader";
import { getApiErrorMessage } from "@/lib/api/errors";
import { toast } from "sonner";

export default function PlannerPage() {
  const router = useRouter();
  const [prompt, setPrompt] = useState("");
  const [loading, setLoading] = useState(false);

  async function handlePlan() {
    if (!prompt.trim()) {
      toast.error("Describe your dream trip first");
      return;
    }
    setLoading(true);
    try {
      const created = await createPlannerSession(prompt.trim());
      const sessionId = created.data?.id;
      if (!sessionId) throw new Error("No session");
      await planSession(sessionId);
      router.push(`/planner/results/${sessionId}`);
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Could not generate plan. Try again."));
      setLoading(false);
    }
  }

  return (
    <>
      <AiGenerationLoader active={loading} />
      <div className="mx-auto max-w-3xl pb-16 pt-6">
        <div className="text-center">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-accent/15">
            <Sparkles className="h-7 w-7 text-accent" />
          </div>
          <h1 className="mt-6 font-display text-3xl font-bold text-primary">AI Travel Planner</h1>
          <p className="mt-2 text-text-secondary">
            Describe your trip in plain language — we&apos;ll find stays, transport, and build your itinerary.
          </p>
        </div>

        <div className="mt-10 rounded-2xl border border-border bg-surface/60 p-6 shadow-sm">
          <label htmlFor="trip-prompt" className="text-sm font-medium text-primary">
            What kind of trip do you want?
          </label>
          <textarea
            id="trip-prompt"
            rows={5}
            value={prompt}
            onChange={(e) => setPrompt(e.target.value)}
            placeholder="e.g. 5-day Manali trip under ₹25,000 with bike rental and hotel near Mall Road…"
            className="mt-3 w-full resize-none rounded-xl border border-border bg-background px-4 py-3 text-sm text-primary placeholder:text-text-muted focus:outline-none focus:ring-2 focus:ring-accent/40"
          />
          <div className="mt-4 flex flex-wrap gap-2">
            {EXAMPLE_PROMPTS.map((ex) => (
              <button
                key={ex}
                type="button"
                onClick={() => setPrompt(ex)}
                className="rounded-full border border-border px-3 py-1 text-xs text-text-secondary hover:border-accent/50 hover:text-primary"
              >
                {ex.slice(0, 48)}…
              </button>
            ))}
          </div>
          <Button className="mt-6 w-full sm:w-auto" size="lg" onClick={handlePlan} disabled={loading}>
            Plan my trip <ArrowRight className="ml-2 h-4 w-4" />
          </Button>
        </div>

        <div className="mt-10 flex flex-wrap justify-center gap-6 text-sm text-text-secondary">
          <span>Hotels · Hostels · Homestays</span>
          <span>Taxi · Bus · Bikes · Cars</span>
          <span>Budget-aware · Bookable links</span>
        </div>
      </div>
    </>
  );
}
