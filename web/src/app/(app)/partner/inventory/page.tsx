"use client";

import { useMemo, useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { toast } from "sonner";
import { getApiErrorMessage } from "@/lib/api/errors";
import { RoomInventoryPanel } from "@/components/partner/room-inventory-panel";
import { VehicleInventoryPanel } from "@/components/partner/vehicle-inventory-panel";
import { BusRoutesPanel } from "@/components/partner/bus-routes-panel";
import {
  getPartnerProfile,
  listPartnerInventories,
  createInventory,
  updateInventory,
  deleteInventory,
  inventoryDetailToCard,
} from "@/lib/api/bookings";
import {
  inventoryTypeForPartner,
  isStayPartner,
  isVehiclePartner,
  isBusPartner,
  filterInventoryByPartnerType,
} from "@/lib/constants/partner";
import type { VehicleUiStatus } from "@/lib/constants/partner";
import type { InventoryCard, PartnerType } from "@/lib/api/bookings";
import { useAuthStore } from "@/store/auth-store";

export default function PartnerInventoryPage() {
  const qc = useQueryClient();
  const user = useAuthStore((s) => s.user);
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const [optimistic, setOptimistic] = useState<Record<string, InventoryCard>>({});
  const [vehicleStatuses, setVehicleStatuses] = useState<Record<string, VehicleUiStatus>>({});

  const { data: profile, isLoading: profileLoading } = useQuery({
    queryKey: ["partner-profile"],
    queryFn: () => getPartnerProfile(),
    enabled: isAuthenticated,
    retry: false,
  });

  const {
    data: inventoryPage,
    refetch,
    isError: inventoryError,
    error: inventoryErr,
    isLoading: inventoryLoading,
  } = useQuery({
    queryKey: ["partner-inventories"],
    queryFn: () => listPartnerInventories(),
    enabled: isAuthenticated && !!profile?.data,
    retry: false,
  });

  const partnerType =
    (profile?.data?.partnerType as string | undefined) ??
    (user?.partner?.businessType as string | undefined) ??
    "HOTEL_OWNER";

  const allItems = useMemo(() => {
    const fromApi = inventoryPage?.data?.content ?? [];
    const merged = fromApi.map((i) => optimistic[i.id] ?? i);
    const optimisticOnly = Object.values(optimistic).filter(
      (o) => !fromApi.some((i) => i.id === o.id)
    );
    return [...optimisticOnly, ...merged];
  }, [inventoryPage, optimistic]);

  /** Vehicle partners see full fleet; stay partners hide bikes/cars from room list. */
  const items = useMemo(() => {
    if (isVehiclePartner(partnerType)) return allItems;
    return filterInventoryByPartnerType(allItems, partnerType);
  }, [allItems, partnerType]);

  const resolvedPartnerType = partnerType as PartnerType;

  const onToggleStatus = async (id: string, active: boolean) => {
    const item = items.find((x) => x.id === id);
    if (!item) return;
    const next = { ...item, status: active ? "ACTIVE" : "INACTIVE" };
    setOptimistic((p) => ({ ...p, [id]: next }));
    try {
      await updateInventory(id, { status: active ? "ACTIVE" : "INACTIVE" });
      await refetch();
    } catch {
      setOptimistic((p) => {
        const copy = { ...p };
        delete copy[id];
        return copy;
      });
    }
  };

  const onCreate = async (payload: Record<string, unknown>) => {
    if (!profile?.data && profileLoading) {
      toast.error("Loading partner profile… try again in a moment");
      throw new Error("Profile loading");
    }
    try {
      const res = await createInventory({
        ...payload,
        city: profile?.data?.city ?? "Manali",
        state: profile?.data?.state,
        inventoryType: inventoryTypeForPartner(resolvedPartnerType),
        currency: "INR",
      });
      const card = inventoryDetailToCard(res.data);
      setOptimistic((p) => ({ ...p, [card.id]: card }));
      qc.setQueryData<typeof inventoryPage>(["partner-inventories"], (old) => {
        const prev = old?.data?.content ?? [];
        if (prev.some((i) => i.id === card.id)) return old;
        return {
          success: true,
          message: old?.message ?? "OK",
          timestamp: old?.timestamp ?? new Date().toISOString(),
          data: {
            content: [card, ...prev],
            totalElements: (old?.data?.totalElements ?? prev.length) + 1,
          },
        };
      });
      await qc.invalidateQueries({ queryKey: ["partner-inventories"] });
      await refetch();
    } catch (e: unknown) {
      toast.error(getApiErrorMessage(e, "Could not save inventory"));
      throw e;
    }
  };

  const onDelete = async (id: string) => {
    await deleteInventory(id);
    setOptimistic((p) => {
      const copy = { ...p };
      delete copy[id];
      return copy;
    });
    await refetch();
  };

  return (
    <div className="mx-auto max-w-6xl pb-8">
      <Link href="/partner/dashboard" className="text-sm link-accent">
        ← Dashboard
      </Link>
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Inventory</h1>
      <p className="text-text-secondary">Manage rooms, vehicles, or routes</p>

      {inventoryError && (
        <div className="mt-4 rounded-xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-300">
          Could not load inventory: {getApiErrorMessage(inventoryErr, "Unknown error")}
        </div>
      )}

      {profileLoading || inventoryLoading ? (
        <p className="mt-8 text-text-secondary">Loading inventory…</p>
      ) : (
        <div className="mt-8">
          {isStayPartner(partnerType) && (
            <RoomInventoryPanel
              items={items}
              onToggleStatus={onToggleStatus}
              onCreate={onCreate}
              onDelete={onDelete}
            />
          )}
          {isVehiclePartner(partnerType) && (
            <VehicleInventoryPanel
              items={items}
              vehicleStatuses={vehicleStatuses}
              onStatusChange={(id, s) => setVehicleStatuses((p) => ({ ...p, [id]: s }))}
              onCreate={onCreate}
            />
          )}
          {isBusPartner(partnerType) && <BusRoutesPanel />}
          {!isStayPartner(partnerType) &&
            !isVehiclePartner(partnerType) &&
            !isBusPartner(partnerType) && (
              <RoomInventoryPanel
                items={items}
                onToggleStatus={onToggleStatus}
                onCreate={onCreate}
                onDelete={onDelete}
              />
            )}
        </div>
      )}
    </div>
  );
}
