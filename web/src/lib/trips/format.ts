export function formatInr(amount: number | undefined | null): string {
  const n = Number(amount) || 0;
  return `₹${n.toLocaleString("en-IN")}`;
}

export function tripDurationLabel(startDate: string, endDate: string): string | null {
  if (!startDate || !endDate) return null;
  const start = new Date(startDate);
  const end = new Date(endDate);
  if (end < start) return null;
  const ms = end.getTime() - start.getTime();
  const nights = Math.max(0, Math.round(ms / 86400000));
  const days = nights + 1;
  return `Your trip: ${nights} night${nights !== 1 ? "s" : ""}, ${days} day${days !== 1 ? "s" : ""}`;
}

export function formatDayLabel(planDate: string, dayNumber: number): string {
  const d = new Date(planDate);
  const weekday = d.toLocaleDateString("en-IN", { weekday: "long" });
  const date = d.toLocaleDateString("en-IN", { day: "numeric", month: "short" });
  return `Day ${dayNumber} — ${weekday}, ${date}`;
}
