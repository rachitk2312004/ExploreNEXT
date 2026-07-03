"use client";

import { use, useState } from "react";
import Link from "next/link";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import { OperatorForm } from "@/components/partner/bike/operator-form";
import { FleetManager } from "@/components/partner/bike/fleet-manager";
import { BookingsManager } from "@/components/partner/bike/bookings-manager";
import { BikeReviewsManager } from "@/components/partner/bike/reviews-manager";
import { ImageManager } from "@/components/partner/hotel/image-manager";
import {
  deleteBikeOperatorImage,
  getMyBikeOperator,
  listBikeOperatorImages,
  setBikeOperatorStatus,
  uploadBikeOperatorImage,
  type BikeOperator,
} from "@/lib/api/bikes";
import type { PropertyStatus } from "@/lib/api/hotels";
import { MapPin } from "lucide-react";

const TABS = ["Profile", "Pricing", "Fleet", "Bookings", "Maintenance", "Photos", "Reviews"] as const;
type Tab = (typeof TABS)[number];

const STATUS_STYLES: Record<PropertyStatus, string> = {
  DRAFT: "bg-white/10 text-text-secondary",
  PENDING: "bg-amber-500/15 text-amber-300",
  APPROVED: "bg-emerald-500/15 text-emerald-300",
  REJECTED: "bg-red-500/15 text-red-300",
  SUSPENDED: "bg-red-500/15 text-red-300",
};

export default function ManageBikePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const qc = useQueryClient();
  const [tab, setTab] = useState<Tab>("Profile");

  const { data: opRes, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["my-bike", id],
    queryFn: () => getMyBikeOperator(id),
    retry: false,
  });

  const { data: imagesRes, refetch: refetchImages } = useQuery({
    queryKey: ["bike-images", id],
    queryFn: () => listBikeOperatorImages(id),
  });

  const operator: BikeOperator | undefined = opRes?.data;
  const images = imagesRes?.data ?? [];

  const onStatus = async (status: PropertyStatus) => {
    try {
      await setBikeOperatorStatus(id, status);
      toast.success(status === "PENDING" ? "Submitted for review" : "Status updated");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not update status"));
    }
  };

  if (isLoading) return <p className="p-6 text-text-secondary">Loading…</p>;
  if (isError || !operator)
    return (
      <div className="p-6">
        <p className="text-red-300">{getApiErrorMessage(error, "Operator not found")}</p>
        <Button asChild variant="outline" className="mt-4">
          <Link href="/partner/bikes">Back</Link>
        </Button>
      </div>
    );

  return (
    <div className="mx-auto max-w-5xl pb-10">
      <Link href="/partner/bikes" className="text-sm link-accent">← My bikes</Link>

      <div className="mt-3 flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex items-center gap-3">
            <h1 className="font-display text-2xl font-semibold text-primary">{operator.name}</h1>
            <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[operator.status]}`}>{operator.status}</span>
          </div>
          <p className="mt-1 flex items-center gap-1 text-sm text-text-secondary">
            <MapPin className="h-3.5 w-3.5" /> {operator.baseCity}, {operator.country} · {operator.bikeCount} bikes
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          {(operator.status === "DRAFT" || operator.status === "REJECTED") && (
            <Button size="sm" onClick={() => onStatus("PENDING")}>Submit for review</Button>
          )}
          {operator.status === "PENDING" && (
            <Button size="sm" variant="outline" onClick={() => onStatus("DRAFT")}>Withdraw</Button>
          )}
        </div>
      </div>

      <div className="mt-6 flex flex-wrap gap-1 border-b border-white/10">
        {TABS.map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={`px-4 py-2 text-sm font-medium transition ${
              tab === t ? "border-b-2 border-primary text-text-primary" : "text-text-secondary hover:text-text-primary"
            }`}
          >
            {t}
          </button>
        ))}
      </div>

      <div className="mt-6">
        {tab === "Profile" && (
          <OperatorForm operator={operator} mode="profile" onSaved={() => qc.invalidateQueries({ queryKey: ["my-bike", id] })} />
        )}
        {tab === "Pricing" && (
          <OperatorForm operator={operator} mode="pricing" onSaved={() => qc.invalidateQueries({ queryKey: ["my-bike", id] })} />
        )}
        {tab === "Fleet" && <FleetManager operatorId={id} />}
        {tab === "Maintenance" && <FleetManager operatorId={id} />}
        {tab === "Bookings" && <BookingsManager operatorId={id} />}
        {tab === "Photos" && (
          <ImageManager
            title="Business photos"
            images={images}
            onUpload={async (file) => {
              await uploadBikeOperatorImage(id, file);
              await refetchImages();
            }}
            onDelete={async (imageId) => {
              await deleteBikeOperatorImage(id, imageId);
              await refetchImages();
            }}
          />
        )}
        {tab === "Reviews" && <BikeReviewsManager operatorId={id} />}
      </div>
    </div>
  );
}
