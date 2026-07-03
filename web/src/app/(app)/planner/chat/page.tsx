"use client";

import { Suspense } from "react";
import PlannerChatContent from "./chat-content";

export default function PlannerChatPage() {
  return (
    <Suspense fallback={<p className="p-10 text-text-secondary">Loading chat…</p>}>
      <PlannerChatContent />
    </Suspense>
  );
}
