"use client";

import { use, useState } from "react";
import Link from "next/link";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import { HouseDetailsForm } from "@/components/partner/house/details-form";
import { HouseAvailabilityManager } from "@/components/partner/house/availability-manager";
import { HouseBookingsManager } from "@/components/partner/house/bookings-manager";
import { HouseReviewsManager } from "@/components/partner/house/reviews-manager";
import { ImageManager } from "@/components/partner/hotel/image-manager";
import {
  deleteHouseImage,
  getMyHouse,
  houseTypeLabel,
  listHouseAmenities,
  listHouseImages,
  setHouseStatus,
  setHouseThumbnail,
  uploadHouseImage,
  type House,
} from "@/lib/api/houses";
import type { PropertyStatus } from "@/lib/api/hotels";
import { MapPin } from "lucide-react";

const TABS = ["Details", "Availability", "Photos", "Bookings", "Reviews"] as const;
type Tab = (typeof TABS)[number];

const STATUS_STYLES: Record<PropertyStatus, string> = {
  DRAFT: "bg-white/10 text-text-secondary",
  PENDING: "bg-amber-500/15 text-amber-300",
  APPROVED: "bg-emerald-500/15 text-emerald-300",
  REJECTED: "bg-red-500/15 text-red-300",
  SUSPENDED: "bg-red-500/15 text-red-300",
};

export default function ManageHousePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const qc = useQueryClient();
  const [tab, setTab] = useState<Tab>("Details");

  const { data: houseRes, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["my-house", id],
    queryFn: () => getMyHouse(id),
    retry: false,
  });

  const { data: amenitiesRes } = useQuery({
    queryKey: ["house-amenities"],
    queryFn: () => listHouseAmenities(),
    staleTime: 1000 * 60 * 10,
  });

  const { data: imagesRes, refetch: refetchImages } = useQuery({
    queryKey: ["house-images", id],
    queryFn: () => listHouseImages(id),
  });

  const house: House | undefined = houseRes?.data;
  const amenities = amenitiesRes?.data ?? [];
  const images = imagesRes?.data ?? [];

  const onStatus = async (status: PropertyStatus) => {
    try {
      await setHouseStatus(id, status);
      toast.success(status === "PENDING" ? "Submitted for review" : "Status updated");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not update status"));
    }
  };

  if (isLoading) return <p className="p-6 text-text-secondary">Loading property…</p>;
  if (isError || !house)
    return (
      <div className="p-6">
        <p className="text-red-300">{getApiErrorMessage(error, "Property not found")}</p>
        <Button asChild variant="outline" className="mt-4">
          <Link href="/partner/houses">Back to properties</Link>
        </Button>
      </div>
    );

  return (
    <div className="mx-auto max-w-5xl pb-10">
      <Link href="/partner/houses" className="text-sm link-accent">
        ← My homestays
      </Link>

      <div className="mt-3 flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex items-center gap-3">
            <h1 className="font-display text-2xl font-semibold text-primary">{house.name}</h1>
            <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[house.status]}`}>
              {house.status}
            </span>
          </div>
          <p className="mt-1 flex items-center gap-1 text-sm text-text-secondary">
            <MapPin className="h-3.5 w-3.5" /> {house.city}, {house.country} · {houseTypeLabel(house.houseType)}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          {(house.status === "DRAFT" || house.status === "REJECTED") && (
            <Button size="sm" onClick={() => onStatus("PENDING")}>
              Submit for review
            </Button>
          )}
          {house.status === "PENDING" && (
            <Button size="sm" variant="outline" onClick={() => onStatus("DRAFT")}>
              Withdraw
            </Button>
          )}
        </div>
      </div>

      {house.status === "REJECTED" && house.moderationNote && (
        <p className="mt-4 rounded-xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-300">
          Rejected: {house.moderationNote}
        </p>
      )}

      <div className="mt-6 flex flex-wrap gap-1 border-b border-white/10">
        {TABS.map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={`px-4 py-2 text-sm font-medium transition ${
              tab === t
                ? "border-b-2 border-primary text-text-primary"
                : "text-text-secondary hover:text-text-primary"
            }`}
          >
            {t}
          </button>
        ))}
      </div>

      <div className="mt-6">
        {tab === "Details" && (
          <HouseDetailsForm
            house={house}
            amenities={amenities}
            onSaved={() => {
              qc.invalidateQueries({ queryKey: ["my-house", id] });
            }}
          />
        )}
        {tab === "Availability" && <HouseAvailabilityManager houseId={id} />}
        {tab === "Photos" && (
          <ImageManager
            title="Property photos"
            images={images}
            onUpload={async (file) => {
              await uploadHouseImage(id, file);
              await refetchImages();
            }}
            onDelete={async (imageId) => {
              await deleteHouseImage(id, imageId);
              await refetchImages();
            }}
            onSetThumbnail={async (imageId) => {
              await setHouseThumbnail(id, imageId);
              await refetchImages();
            }}
          />
        )}
        {tab === "Bookings" && <HouseBookingsManager />}
        {tab === "Reviews" && <HouseReviewsManager houseId={id} />}
      </div>
    </div>
  );
}
