"use client";

export function SeatMapMini({ total, booked }: { total: number; booked: number }) {
  const cols = 4;
  const available = total - booked;

  return (
    <div className="text-right">
      <p className="text-xs text-text-secondary">{available} seats left</p>
      <div className="mt-2 inline-grid gap-1" style={{ gridTemplateColumns: `repeat(${cols}, 1fr)` }}>
        {Array.from({ length: Math.min(total, 16) }).map((_, i) => (
          <span
            key={i}
            className={`h-3 w-3 rounded-sm ${i < booked ? "bg-danger/40" : "bg-success/50"}`}
          />
        ))}
      </div>
    </div>
  );
}
