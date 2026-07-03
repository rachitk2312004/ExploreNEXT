"use client";

import { use, useState } from "react";
import Link from "next/link";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import { HotelDetailsForm } from "@/components/partner/hotel/details-form";
import { RoomsManager } from "@/components/partner/hotel/rooms-manager";
import { ImageManager } from "@/components/partner/hotel/image-manager";
import { BookingsManager } from "@/components/partner/hotel/bookings-manager";
import { ReviewsManager } from "@/components/partner/hotel/reviews-manager";
import {
  deleteHotelImage,
  getMyHotel,
  listAmenities,
  listHotelImages,
  setHotelStatus,
  setHotelThumbnail,
  uploadHotelImage,
  type Hotel,
  type PropertyStatus,
} from "@/lib/api/hotels";
import { MapPin } from "lucide-react";

const TABS = ["Details", "Rooms", "Photos", "Bookings", "Reviews"] as const;
type Tab = (typeof TABS)[number];

const STATUS_STYLES: Record<PropertyStatus, string> = {
  DRAFT: "bg-white/10 text-text-secondary",
  PENDING: "bg-amber-500/15 text-amber-300",
  APPROVED: "bg-emerald-500/15 text-emerald-300",
  REJECTED: "bg-red-500/15 text-red-300",
  SUSPENDED: "bg-red-500/15 text-red-300",
};

export default function ManageHotelPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const qc = useQueryClient();
  const [tab, setTab] = useState<Tab>("Details");

  const { data: hotelRes, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["my-hotel", id],
    queryFn: () => getMyHotel(id),
    retry: false,
  });

  const { data: amenitiesRes } = useQuery({
    queryKey: ["hotel-amenities"],
    queryFn: () => listAmenities(),
    staleTime: 1000 * 60 * 10,
  });

  const { data: imagesRes, refetch: refetchImages } = useQuery({
    queryKey: ["hotel-images", id],
    queryFn: () => listHotelImages(id),
  });

  const hotel: Hotel | undefined = hotelRes?.data;
  const amenities = amenitiesRes?.data ?? [];
  const images = imagesRes?.data ?? [];

  const onStatus = async (status: PropertyStatus) => {
    try {
      await setHotelStatus(id, status);
      toast.success(status === "PENDING" ? "Submitted for review" : "Status updated");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not update status"));
    }
  };

  if (isLoading) return <p className="p-6 text-text-secondary">Loading hotel…</p>;
  if (isError || !hotel)
    return (
      <div className="p-6">
        <p className="text-red-300">{getApiErrorMessage(error, "Hotel not found")}</p>
        <Button asChild variant="outline" className="mt-4">
          <Link href="/partner/hotels">Back to hotels</Link>
        </Button>
      </div>
    );

  return (
    <div className="mx-auto max-w-5xl pb-10">
      <Link href="/partner/hotels" className="text-sm link-accent">
        ← My hotels
      </Link>

      <div className="mt-3 flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex items-center gap-3">
            <h1 className="font-display text-2xl font-semibold text-primary">{hotel.name}</h1>
            <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[hotel.status]}`}>
              {hotel.status}
            </span>
          </div>
          <p className="mt-1 flex items-center gap-1 text-sm text-text-secondary">
            <MapPin className="h-3.5 w-3.5" /> {hotel.city}, {hotel.country}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          {(hotel.status === "DRAFT" || hotel.status === "REJECTED") && (
            <Button size="sm" onClick={() => onStatus("PENDING")}>
              Submit for review
            </Button>
          )}
          {hotel.status === "PENDING" && (
            <Button size="sm" variant="outline" onClick={() => onStatus("DRAFT")}>
              Withdraw
            </Button>
          )}
        </div>
      </div>

      {hotel.status === "REJECTED" && hotel.moderationNote && (
        <p className="mt-4 rounded-xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-300">
          Rejected: {hotel.moderationNote}
        </p>
      )}

      <div className="mt-6 flex gap-1 border-b border-white/10">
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
          <HotelDetailsForm
            hotel={hotel}
            amenities={amenities}
            onSaved={() => {
              qc.invalidateQueries({ queryKey: ["my-hotel", id] });
              toast.success("Saved");
            }}
          />
        )}
        {tab === "Rooms" && <RoomsManager hotelId={id} amenities={amenities} />}
        {tab === "Photos" && (
          <ImageManager
            title="Hotel photos"
            images={images}
            onUpload={async (file) => {
              await uploadHotelImage(id, file);
              await refetchImages();
            }}
            onDelete={async (imageId) => {
              await deleteHotelImage(id, imageId);
              await refetchImages();
            }}
            onSetThumbnail={async (imageId) => {
              await setHotelThumbnail(id, imageId);
              await refetchImages();
            }}
          />
        )}
        {tab === "Bookings" && <BookingsManager />}
        {tab === "Reviews" && <ReviewsManager hotelId={id} />}
      </div>
    </div>
  );
}
