"use client";

import { use, useState } from "react";
import Link from "next/link";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import { HostelDetailsForm } from "@/components/partner/hostel/details-form";
import { DormsManager } from "@/components/partner/hostel/dorms-manager";
import { PrivateRoomsManager } from "@/components/partner/hostel/private-rooms-manager";
import { ImageManager } from "@/components/partner/hotel/image-manager";
import { BookingsManager } from "@/components/partner/hostel/bookings-manager";
import { ReviewsManager } from "@/components/partner/hostel/reviews-manager";
import {
  deleteHostelImage,
  getMyHostel,
  listHostelImages,
  listHostelAmenities,
  setHostelStatus,
  setHostelThumbnail,
  uploadHostelImage,
  type Hostel,
} from "@/lib/api/hostels";
import type { PropertyStatus } from "@/lib/api/hotels";
import { MapPin } from "lucide-react";

const TABS = ["Details", "Dorms", "Private rooms", "Photos", "Bookings", "Reviews"] as const;
type Tab = (typeof TABS)[number];

const STATUS_STYLES: Record<PropertyStatus, string> = {
  DRAFT: "bg-white/10 text-text-secondary",
  PENDING: "bg-amber-500/15 text-amber-300",
  APPROVED: "bg-emerald-500/15 text-emerald-300",
  REJECTED: "bg-red-500/15 text-red-300",
  SUSPENDED: "bg-red-500/15 text-red-300",
};

export default function ManageHostelPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const qc = useQueryClient();
  const [tab, setTab] = useState<Tab>("Details");

  const { data: hostelRes, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["my-hostel", id],
    queryFn: () => getMyHostel(id),
    retry: false,
  });

  const { data: amenitiesRes } = useQuery({
    queryKey: ["hostel-amenities"],
    queryFn: () => listHostelAmenities(),
    staleTime: 1000 * 60 * 10,
  });

  const { data: imagesRes, refetch: refetchImages } = useQuery({
    queryKey: ["hostel-images", id],
    queryFn: () => listHostelImages(id),
  });

  const hostel: Hostel | undefined = hostelRes?.data;
  const amenities = amenitiesRes?.data ?? [];
  const images = imagesRes?.data ?? [];

  const onStatus = async (status: PropertyStatus) => {
    try {
      await setHostelStatus(id, status);
      toast.success(status === "PENDING" ? "Submitted for review" : "Status updated");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not update status"));
    }
  };

  if (isLoading) return <p className="p-6 text-text-secondary">Loading hostel…</p>;
  if (isError || !hostel)
    return (
      <div className="p-6">
        <p className="text-red-300">{getApiErrorMessage(error, "Hostel not found")}</p>
        <Button asChild variant="outline" className="mt-4">
          <Link href="/partner/hostels">Back to hostels</Link>
        </Button>
      </div>
    );

  return (
    <div className="mx-auto max-w-5xl pb-10">
      <Link href="/partner/hostels" className="text-sm link-accent">
        ← My hostels
      </Link>

      <div className="mt-3 flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex items-center gap-3">
            <h1 className="font-display text-2xl font-semibold text-primary">{hostel.name}</h1>
            <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[hostel.status]}`}>
              {hostel.status}
            </span>
          </div>
          <p className="mt-1 flex items-center gap-1 text-sm text-text-secondary">
            <MapPin className="h-3.5 w-3.5" /> {hostel.city}, {hostel.country}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          {(hostel.status === "DRAFT" || hostel.status === "REJECTED") && (
            <Button size="sm" onClick={() => onStatus("PENDING")}>
              Submit for review
            </Button>
          )}
          {hostel.status === "PENDING" && (
            <Button size="sm" variant="outline" onClick={() => onStatus("DRAFT")}>
              Withdraw
            </Button>
          )}
        </div>
      </div>

      {hostel.status === "REJECTED" && hostel.moderationNote && (
        <p className="mt-4 rounded-xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-300">
          Rejected: {hostel.moderationNote}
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
          <HostelDetailsForm
            hostel={hostel}
            amenities={amenities}
            onSaved={() => {
              qc.invalidateQueries({ queryKey: ["my-hostel", id] });
              toast.success("Saved");
            }}
          />
        )}
        {tab === "Dorms" && <DormsManager hostelId={id} amenities={amenities} />}
        {tab === "Private rooms" && <PrivateRoomsManager hostelId={id} amenities={amenities} />}
        {tab === "Photos" && (
          <ImageManager
            title="Hostel photos"
            images={images}
            onUpload={async (file) => {
              await uploadHostelImage(id, file);
              await refetchImages();
            }}
            onDelete={async (imageId) => {
              await deleteHostelImage(id, imageId);
              await refetchImages();
            }}
            onSetThumbnail={async (imageId) => {
              await setHostelThumbnail(id, imageId);
              await refetchImages();
            }}
          />
        )}
        {tab === "Bookings" && <BookingsManager />}
        {tab === "Reviews" && <ReviewsManager hostelId={id} />}
      </div>
    </div>
  );
}
