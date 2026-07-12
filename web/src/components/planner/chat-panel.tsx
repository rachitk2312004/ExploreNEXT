"use client";

import { useState } from "react";
import { chatPlanner } from "@/lib/api/planner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { toast } from "sonner";
import { Send } from "lucide-react";

export function PlannerChatPanel({
  sessionId,
  onUpdated,
}: {
  sessionId: string;
  onUpdated: () => void;
}) {
  const [message, setMessage] = useState("");
  const [reply, setReply] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function handleSend(e: React.FormEvent) {
    e.preventDefault();
    if (!message.trim()) return;
    setLoading(true);
    try {
      const res = await chatPlanner(sessionId, message.trim());
      setReply(res.data?.reply ?? "Updated your plan.");
      setMessage("");
      onUpdated();
    } catch (err) {
      toast.error(getApiErrorMessage(err, "Chat failed"));
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="rounded-2xl border border-border bg-surface/50 p-4">
      {reply && (
        <div className="mb-4 rounded-xl bg-accent/10 px-4 py-3 text-sm text-primary">{reply}</div>
      )}
      <p className="mb-3 text-xs text-text-secondary">
        Try: &quot;Increase budget to ₹30,000&quot;, &quot;Change destination to Shimla&quot;, &quot;Swap hotel for a hostel&quot;
      </p>
      <form onSubmit={handleSend} className="flex gap-2">
        <Input
          value={message}
          onChange={(e) => setMessage(e.target.value)}
          placeholder="Modify your trip…"
          disabled={loading}
        />
        <Button type="submit" disabled={loading || !message.trim()}>
          <Send className="h-4 w-4" />
        </Button>
      </form>
    </div>
  );
}
