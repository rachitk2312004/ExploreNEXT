"use client";

import { cn } from "@/lib/utils";
import { labelize, type SeatClass, type SeatDefinition } from "@/lib/api/buses";

export interface SelectedSeat {
  seatNumber: string;
  seatClass: SeatClass;
  passengerName?: string;
}

interface Props {
  seats: SeatDefinition[];
  selected: SelectedSeat[];
  onChange: (selected: SelectedSeat[]) => void;
  maxSeats?: number;
  readOnly?: boolean;
}

function seatStatus(seat: SeatDefinition): "available" | "booked" | "reserved" | "selected" {
  if (seat.booked) return "booked";
  if (seat.reserved) return "reserved";
  return "available";
}

const STATUS_STYLES = {
  available: "border-white/20 bg-white/10 hover:border-primary hover:bg-primary/20 cursor-pointer",
  selected: "border-primary bg-primary/30 text-primary",
  booked: "border-white/5 bg-white/5 text-text-muted cursor-not-allowed opacity-50",
  reserved: "border-amber-500/40 bg-amber-500/10 text-amber-300 cursor-not-allowed",
};

export function SeatMap({ seats, selected, onChange, maxSeats = 6, readOnly = false }: Props) {
  const selectedNumbers = new Set(selected.map((s) => s.seatNumber));
  const maxRow = Math.max(...seats.map((s) => s.row), 1);
  const maxCol = Math.max(...seats.map((s) => s.col), 1);

  const grid: (SeatDefinition | null)[][] = Array.from({ length: maxRow }, () =>
    Array.from({ length: maxCol }, () => null)
  );
  for (const seat of seats) {
    if (seat.row >= 1 && seat.col >= 1) {
      grid[seat.row - 1][seat.col - 1] = seat;
    }
  }

  const toggle = (seat: SeatDefinition) => {
    if (readOnly || seat.booked || seat.reserved) return;
    const isSelected = selectedNumbers.has(seat.number);
    if (isSelected) {
      onChange(selected.filter((s) => s.seatNumber !== seat.number));
      return;
    }
    if (selected.length >= maxSeats) return;
    onChange([
      ...selected,
      { seatNumber: seat.number, seatClass: seat.seatClass },
    ]);
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between text-xs text-text-secondary">
        <span>Front (driver)</span>
        <div className="flex flex-wrap gap-3">
          <span className="flex items-center gap-1.5">
            <span className="h-3 w-3 rounded border border-white/20 bg-white/10" /> Available
          </span>
          <span className="flex items-center gap-1.5">
            <span className="h-3 w-3 rounded border border-primary bg-primary/30" /> Selected
          </span>
          <span className="flex items-center gap-1.5">
            <span className="h-3 w-3 rounded border border-white/5 bg-white/5 opacity-50" /> Booked
          </span>
          {seats.some((s) => s.ladies) && (
            <span className="text-pink-300">♀ Ladies</span>
          )}
        </div>
      </div>

      <div className="mx-auto max-w-xs space-y-2">
        {grid.map((row, ri) => (
          <div key={ri} className="flex justify-center gap-2">
            {row.map((seat, ci) => {
              if (!seat) {
                return <div key={ci} className="h-10 w-10" />;
              }
              const status = selectedNumbers.has(seat.number) ? "selected" : seatStatus(seat);
              return (
                <button
                  key={seat.number}
                  type="button"
                  disabled={readOnly || seat.booked || seat.reserved}
                  onClick={() => toggle(seat)}
                  title={`${seat.number} · ${labelize(seat.seatClass)}${seat.window ? " · Window" : ""}${seat.ladies ? " · Ladies" : ""}`}
                  className={cn(
                    "flex h-10 w-10 flex-col items-center justify-center rounded-lg border text-[10px] font-medium transition",
                    STATUS_STYLES[status],
                    seat.ladies && status === "available" && "border-pink-500/30"
                  )}
                >
                  {seat.number}
                  {seat.ladies && <span className="text-[8px] text-pink-300">♀</span>}
                </button>
              );
            })}
          </div>
        ))}
      </div>

      {selected.length > 0 && (
        <p className="text-center text-sm text-text-secondary">
          {selected.length} seat{selected.length !== 1 ? "s" : ""} selected
          {maxSeats > 1 && ` (max ${maxSeats})`}
        </p>
      )}
    </div>
  );
}
