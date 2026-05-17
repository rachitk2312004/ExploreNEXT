export function formatInr(amount: number | undefined | null): string {
  const n = Number(amount) || 0;
  return `₹${n.toLocaleString("en-IN")}`;
}

export function formatInrInput(raw: string): string {
  const digits = raw.replace(/\D/g, "");
  if (!digits) return "";
  return Number(digits).toLocaleString("en-IN");
}

export function parseInrInput(formatted: string): number {
  return Number(formatted.replace(/\D/g, "")) || 0;
}

export function tripDurationLabel(startDate: string, endDate: string): string | null {
  if (!startDate || !endDate) return null;
  const start = new Date(startDate);
  const end = new Date(endDate);
  if (end < start) return null;
  const nights = Math.max(0, Math.round((end.getTime() - start.getTime()) / 86400000));
  const days = nights + 1;
  return `${days} days · ${nights} night${nights !== 1 ? "s" : ""}`;
}

export function formatDayHeader(planDate: string, dayNumber: number): string {
  const d = new Date(planDate);
  const weekday = d.toLocaleDateString("en-IN", { weekday: "long" });
  const date = d.toLocaleDateString("en-IN", { day: "numeric", month: "short" });
  return `Day ${dayNumber} — ${weekday}, ${date}`;
}

export function tripStatusLabel(status: string): "Upcoming" | "Draft" | "Completed" {
  if (status === "DRAFT") return "Draft";
  if (status === "COMPLETED" || status === "CANCELLED") return "Completed";
  return "Upcoming";
}

export function daysRemaining(startDate: string, endDate: string): { remaining: number; total: number } {
  const start = new Date(startDate);
  const end = new Date(endDate);
  const now = new Date();
  const total = Math.max(1, Math.round((end.getTime() - start.getTime()) / 86400000) + 1);
  const remaining = Math.max(0, Math.round((end.getTime() - now.getTime()) / 86400000));
  return { remaining, total };
}
