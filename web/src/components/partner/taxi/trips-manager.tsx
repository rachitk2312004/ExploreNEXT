"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  acceptRide,
  assignRide,
  cancelPartnerRide,
  completeRide,
  listDrivers,
  listVehicles,
  markRideArriving,
  partnerTaxiBookings,
  startRide,
  RIDE_STATUS_LABEL,
  labelize,
  type RideStatus,
  type TaxiBooking,
} from "@/lib/api/taxis";
import { formatInr } from "@/lib/trips/format";

const STATUS_STYLES: Record<RideStatus, string> = {
  REQUESTED: "bg-amber-500/15 text-amber-300",
  ACCEPTED: "bg-blue-500/15 text-blue-300",
  DRIVER_ASSIGNED: "bg-indigo-500/15 text-indigo-300",
  DRIVER_ARRIVING: "bg-purple-500/15 text-purple-300",
  RIDE_STARTED: "bg-emerald-500/15 text-emerald-300",
  RIDE_COMPLETED: "bg-white/10 text-text-secondary",
  CANCELLED: "bg-red-500/15 text-red-300",
  REFUNDED: "bg-red-500/15 text-red-300",
};

interface Props {
  operatorId: string;
}

export function TripsManager({ operatorId }: Props) {
  const [assigningId, setAssigningId] = useState<string | null>(null);
  const [vehicleId, setVehicleId] = useState("");
  const [driverId, setDriverId] = useState("");
  const [busy, setBusy] = useState(false);

  const { data, refetch, isLoading } = useQuery({
    queryKey: ["partner-taxi-bookings"],
    queryFn: () => partnerTaxiBookings(0, 50),
  });
  const { data: vehiclesRes } = useQuery({
    queryKey: ["vehicles", operatorId],
    queryFn: () => listVehicles(operatorId),
  });
  const { data: driversRes } = useQuery({
    queryKey: ["drivers", operatorId],
    queryFn: () => listDrivers(operatorId),
  });

  const allRides: TaxiBooking[] = data?.data?.content ?? [];
  const rides = allRides.filter((r) => r.operatorId === operatorId);
  const vehicles = vehiclesRes?.data ?? [];
  const drivers = driversRes?.data ?? [];

  const act = async (fn: () => Promise<unknown>, msg: string) => {
    setBusy(true);
    try {
      await fn();
      toast.success(msg);
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Action failed"));
    } finally {
      setBusy(false);
    }
  };

  const onAssign = async (rideId: string) => {
    if (!vehicleId || !driverId) {
      toast.error("Select both a vehicle and a driver");
      return;
    }
    await act(() => assignRide(rideId, vehicleId, driverId), "Driver assigned");
    setAssigningId(null);
    setVehicleId("");
    setDriverId("");
  };

  const selectCls = "h-10 w-full rounded-lg border border-white/10 bg-white/5 px-2 text-sm text-text-primary";

  return (
    <div>
      <h3 className="font-semibold text-text-primary">Trips ({rides.length})</h3>
      {isLoading ? (
        <p className="mt-4 text-sm text-text-secondary">Loading trips…</p>
      ) : rides.length === 0 ? (
        <p className="mt-4 text-sm text-text-secondary">No trips yet.</p>
      ) : (
        <div className="mt-4 space-y-4">
          {rides.map((r) => (
            <div key={r.id} className="rounded-xl border border-white/10 bg-white/5 p-4">
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <p className="font-medium text-text-primary">{labelize(r.serviceType)}</p>
                  <p className="mt-1 text-sm text-text-secondary">
                    {r.pickupAddress}
                    {r.destinationAddress && ` → ${r.destinationAddress}`}
                  </p>
                  <p className="mt-1 text-xs text-text-muted">
                    {new Date(r.scheduledAt).toLocaleString()} · {r.passengers} pax · {formatInr(r.totalAmount)}
                  </p>
                  {r.driverName && (
                    <p className="mt-1 text-xs text-text-secondary">
                      Driver: {r.driverName}
                      {r.vehicleName && ` · ${r.vehicleName}`}
                    </p>
                  )}
                </div>
                <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[r.status]}`}>
                  {RIDE_STATUS_LABEL[r.status]}
                </span>
              </div>

              <div className="mt-3 flex flex-wrap gap-2">
                {r.status === "REQUESTED" && (
                  <Button size="sm" disabled={busy} onClick={() => act(() => acceptRide(r.id), "Ride accepted")}>
                    Accept
                  </Button>
                )}
                {(r.status === "REQUESTED" || r.status === "ACCEPTED" || r.status === "DRIVER_ASSIGNED") && (
                  <Button size="sm" variant="outline" disabled={busy} onClick={() => setAssigningId(assigningId === r.id ? null : r.id)}>
                    {assigningId === r.id ? "Cancel assign" : r.driverId ? "Reassign" : "Assign"}
                  </Button>
                )}
                {r.status === "DRIVER_ASSIGNED" && (
                  <Button size="sm" variant="outline" disabled={busy} onClick={() => act(() => markRideArriving(r.id), "Marked arriving")}>
                    Driver arriving
                  </Button>
                )}
                {(r.status === "DRIVER_ASSIGNED" || r.status === "DRIVER_ARRIVING") && (
                  <Button size="sm" disabled={busy} onClick={() => act(() => startRide(r.id), "Ride started")}>
                    Start ride
                  </Button>
                )}
                {r.status === "RIDE_STARTED" && (
                  <Button size="sm" disabled={busy} onClick={() => act(() => completeRide(r.id), "Ride completed")}>
                    Complete
                  </Button>
                )}
                {["REQUESTED", "ACCEPTED", "DRIVER_ASSIGNED", "DRIVER_ARRIVING"].includes(r.status) && (
                  <Button
                    size="sm"
                    variant="ghost"
                    disabled={busy}
                    onClick={() => {
                      const reason = prompt("Cancellation reason (optional)") ?? undefined;
                      act(() => cancelPartnerRide(r.id, reason), "Ride cancelled");
                    }}
                  >
                    Cancel
                  </Button>
                )}
              </div>

              {assigningId === r.id && (
                <div className="mt-3 grid gap-3 rounded-lg border border-white/10 bg-black/20 p-3 sm:grid-cols-2">
                  <div>
                    <label className="mb-1 block text-xs text-text-secondary">Vehicle</label>
                    <select className={selectCls} value={vehicleId} onChange={(e) => setVehicleId(e.target.value)}>
                      <option value="">Select vehicle</option>
                      {vehicles
                        .filter((v) => v.status === "ACTIVE")
                        .map((v) => (
                          <option key={v.id} value={v.id}>
                            {v.name} ({v.registrationNumber})
                          </option>
                        ))}
                    </select>
                  </div>
                  <div>
                    <label className="mb-1 block text-xs text-text-secondary">Driver</label>
                    <select className={selectCls} value={driverId} onChange={(e) => setDriverId(e.target.value)}>
                      <option value="">Select driver</option>
                      {drivers
                        .filter((d) => d.active && d.available)
                        .map((d) => (
                          <option key={d.id} value={d.id}>
                            {d.name}
                          </option>
                        ))}
                    </select>
                  </div>
                  <div className="sm:col-span-2">
                    <Button size="sm" disabled={busy} onClick={() => onAssign(r.id)}>
                      Confirm assignment
                    </Button>
                  </div>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
