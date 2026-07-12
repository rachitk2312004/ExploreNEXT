"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { listMyBuses } from "@/lib/api/buses";
import { Button } from "@/components/ui/button";

/** Partner bus routes overview — links into real operator route managers. */
export function BusRoutesPanel() {
  const { data, isLoading, isError } = useQuery({
    queryKey: ["partner-buses"],
    queryFn: () => listMyBuses(),
  });
  const operators = data?.data ?? [];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="font-display text-lg font-semibold text-primary">Bus routes</h2>
        <Link href="/partner/buses">
          <Button variant="outline" size="sm">
            Manage fleet & routes
          </Button>
        </Link>
      </div>
      {isLoading ? (
        <p className="text-sm text-text-secondary">Loading operators…</p>
      ) : isError ? (
        <p className="text-sm text-text-secondary">Unable to load bus operators.</p>
      ) : operators.length === 0 ? (
        <p className="text-sm text-text-secondary">
          No bus operators yet. Create an operator under Partner → Buses to add routes.
        </p>
      ) : (
        <ul className="space-y-3">
          {operators.map((op) => (
            <li key={op.id} className="card-tactile flex flex-wrap items-center justify-between gap-3 p-4">
              <div>
                <p className="font-semibold text-primary">{op.name}</p>
                <p className="text-sm text-text-secondary">
                  {op.routeCount ?? 0} routes · {op.status}
                </p>
              </div>
              <Link href={`/partner/buses/${op.id}`}>
                <Button size="sm">Open routes</Button>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
