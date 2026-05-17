"use client";

import { useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { Pencil, Plus, Trash2 } from "lucide-react";
import { useAuthStore } from "@/store/auth-store";
import {
  createAdminPlace,
  deleteAdminPlace,
  deleteAdminPlaceMedia,
  getPlace,
  getPendingPlaces,
  listAdminPlaces,
  moderatePlace,
  updateAdminPlace,
  uploadPlaceMediaBatch,
  type AdminPlacePayload,
  type PlaceCard,
} from "@/lib/api/places";
import { Button } from "@/components/ui/button";
import { PlaceFormPanel, type PlaceFormMediaResult } from "@/components/admin/place-form-panel";
import type { ExistingPlaceMedia } from "@/components/places/place-media-upload";
import { ConfirmDialog } from "@/components/admin/confirm-dialog";
import { cn } from "@/lib/utils";

type Section = "pending" | "all" | "create";

export default function AdminPlacesPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const qc = useQueryClient();
  const [section, setSection] = useState<Section>("pending");
  const [statusFilter, setStatusFilter] = useState<string>("");
  const [rejectId, setRejectId] = useState<string | null>(null);
  const [reason, setReason] = useState("");
  const [editPlace, setEditPlace] = useState<PlaceCard | null>(null);
  const [deleteId, setDeleteId] = useState<string | null>(null);
  const [editForm, setEditForm] = useState<AdminPlacePayload | null>(null);
  const [editExistingMedia, setEditExistingMedia] = useState<ExistingPlaceMedia[]>([]);
  const [loadingEdit, setLoadingEdit] = useState(false);

  const syncPlaceMedia = async (
    placeId: string,
    media: PlaceFormMediaResult,
    existingCountBefore: number
  ) => {
    for (const mediaId of media.removeMediaIds) {
      await deleteAdminPlaceMedia(placeId, mediaId);
    }
    const startOrder = existingCountBefore - media.removeMediaIds.length;
    await uploadPlaceMediaBatch(placeId, media.newFiles, Math.max(0, startOrder), true);
  };

  const { data: pendingData, isLoading: pendingLoading } = useQuery({
    queryKey: ["admin-places-pending"],
    queryFn: () => getPendingPlaces(),
    enabled: isAdmin && section === "pending",
  });

  const { data: allData, isLoading: allLoading } = useQuery({
    queryKey: ["admin-places-all", statusFilter],
    queryFn: () =>
      listAdminPlaces({
        status: statusFilter || undefined,
        page: 0,
        size: 50,
      }),
    enabled: isAdmin && section === "all",
  });

  const pending = pendingData?.data?.content ?? [];
  const allPlaces = allData?.data?.content ?? [];

  const approve = async (id: string) => {
    await moderatePlace(id, { approved: true, verify: true });
    qc.invalidateQueries({ queryKey: ["admin-places-pending"] });
    qc.invalidateQueries({ queryKey: ["admin-places-all"] });
  };

  const reject = async () => {
    if (!rejectId) return;
    await moderatePlace(rejectId, { approved: false, rejectionReason: reason });
    setRejectId(null);
    setReason("");
    qc.invalidateQueries({ queryKey: ["admin-places-pending"] });
  };

  const openEdit = async (place: PlaceCard) => {
    setEditPlace(place);
    setLoadingEdit(true);
    try {
      const detail = await getPlace(place.slug);
      const d = detail.data;
      setEditForm({
        name: d?.name ?? place.name,
        shortDescription: d?.shortDescription,
        fullDescription: d?.fullDescription,
        city: d?.city ?? place.city,
        state: d?.state,
        country: d?.country ?? "India",
        latitude: d?.latitude ?? 0,
        longitude: d?.longitude ?? 0,
        categoryIds: d?.categories?.map((c) => c.id!).filter(Boolean) ?? [],
        address: d?.address,
        ticket: d?.ticket
          ? {
              freeEntry: d.ticket.freeEntry,
              currency: d.ticket.currency ?? "INR",
              adultPrice: d.ticket.adultPrice,
            }
          : { freeEntry: true, currency: "INR" },
      });
      setEditExistingMedia(
        (d?.media ?? [])
          .filter((m) => m.id)
          .map((m) => ({
            id: m.id!,
            url: m.url,
            type: m.type,
          }))
      );
    } finally {
      setLoadingEdit(false);
    }
  };

  const confirmDelete = async () => {
    if (!deleteId) return;
    await deleteAdminPlace(deleteId);
    setDeleteId(null);
    qc.invalidateQueries({ queryKey: ["admin-places-all"] });
    qc.invalidateQueries({ queryKey: ["admin-places-pending"] });
  };

  if (!isAdmin) return <p className="text-danger">Admin access required</p>;

  const sections: { id: Section; label: string }[] = [
    { id: "pending", label: "Pending review" },
    { id: "all", label: "All places" },
    { id: "create", label: "Add place" },
  ];

  return (
    <div>
      <h1 className="font-display text-2xl font-semibold text-primary">Places to visit</h1>
      <p className="mt-1 text-sm text-text-secondary">
        Moderate user submissions, add destinations, edit or remove listings.
      </p>

      <div className="mt-6 flex flex-wrap gap-2">
        {sections.map((s) => (
          <button
            key={s.id}
            type="button"
            onClick={() => setSection(s.id)}
            className={cn(
              "rounded-full px-4 py-2 text-sm font-medium",
              section === s.id ? "bg-primary text-white" : "bg-surface text-text-secondary"
            )}
          >
            {s.label}
            {s.id === "pending" && pending.length > 0 && (
              <span className="ml-1 rounded-full bg-accent px-1.5 text-xs text-white">
                {pending.length}
              </span>
            )}
          </button>
        ))}
        <Link
          href="/admin/categories"
          className="ml-auto rounded-full border border-border px-4 py-2 text-sm font-medium text-text-secondary hover:text-primary"
        >
          Manage categories →
        </Link>
      </div>

      {section === "pending" && (
        <>
          {pendingLoading && <p className="mt-8 text-text-secondary">Loading…</p>}
          <ul className="mt-8 grid gap-4 sm:grid-cols-2">
            {pending.map((place) => (
              <li key={place.id} className="card-tactile overflow-hidden">
                <div className="aspect-video bg-border">
                  {place.coverImageUrl ? (
                    // eslint-disable-next-line @next/next/no-img-element
                    <img src={place.coverImageUrl} alt="" className="h-full w-full object-cover" />
                  ) : (
                    <div className="flex h-full items-center justify-center text-3xl">📍</div>
                  )}
                </div>
                <div className="p-4">
                  <p className="font-semibold text-primary">{place.name}</p>
                  <p className="text-sm text-text-secondary">
                    {place.categoryNames?.join(", ")} · {place.city}
                  </p>
                  <div className="mt-4 flex gap-2">
                    <Button size="sm" onClick={() => approve(place.id)}>
                      Approve
                    </Button>
                    <Button size="sm" variant="outline" onClick={() => setRejectId(place.id)}>
                      Reject
                    </Button>
                  </div>
                </div>
              </li>
            ))}
          </ul>
          {pending.length === 0 && !pendingLoading && (
            <p className="mt-12 text-center text-text-secondary">No pending submissions.</p>
          )}
        </>
      )}

      {section === "all" && (
        <>
          <div className="mt-6 flex flex-wrap gap-2">
            {["", "APPROVED", "PENDING", "REJECTED"].map((s) => (
              <button
                key={s || "all"}
                type="button"
                onClick={() => setStatusFilter(s)}
                className={cn(
                  "rounded-full px-3 py-1.5 text-xs font-medium",
                  statusFilter === s ? "bg-primary/10 text-primary" : "text-text-secondary"
                )}
              >
                {s || "All"}
              </button>
            ))}
          </div>
          {allLoading && <p className="mt-8 text-text-secondary">Loading…</p>}
          <div className="mt-6 overflow-hidden rounded-[14px] border border-border">
            <table className="w-full text-left text-sm">
              <thead className="bg-background text-text-secondary">
                <tr>
                  <th className="px-4 py-3">Name</th>
                  <th className="px-4 py-3">City</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {allPlaces.map((place) => (
                  <tr key={place.id} className="border-t border-border">
                    <td className="px-4 py-3 font-medium text-primary">{place.name}</td>
                    <td className="px-4 py-3 text-text-secondary">{place.city}</td>
                    <td className="px-4 py-3">
                      <span className="rounded-full bg-background px-2 py-0.5 text-xs">
                        {place.status ?? "—"}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-right">
                      <button
                        type="button"
                        className="mr-2 inline-flex rounded-lg p-2 hover:bg-background"
                        onClick={() => openEdit(place)}
                        aria-label="Edit"
                      >
                        <Pencil className="h-4 w-4" />
                      </button>
                      <button
                        type="button"
                        className="inline-flex rounded-lg p-2 text-danger hover:bg-danger/10"
                        onClick={() => setDeleteId(place.id)}
                        aria-label="Delete"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {allPlaces.length === 0 && !allLoading && (
              <p className="p-8 text-center text-text-secondary">No places found.</p>
            )}
          </div>
        </>
      )}

      {section === "create" && (
        <div className="mt-8 max-w-2xl">
          <PlaceFormPanel
            submitLabel="Create place"
            onSubmit={async (payload, media) => {
              const res = await createAdminPlace(payload);
              const placeId = res.data?.id;
              if (placeId) {
                await syncPlaceMedia(placeId, media, 0);
              }
              qc.invalidateQueries({ queryKey: ["admin-places-all"] });
              setSection("all");
            }}
          />
        </div>
      )}

      {editPlace && editForm && !loadingEdit && (
        <div className="fixed inset-0 z-50 overflow-y-auto bg-primary-dark/50 p-4">
          <div className="mx-auto max-w-2xl py-8">
            <h2 className="mb-4 font-display text-xl font-semibold text-white">Edit {editPlace.name}</h2>
            <PlaceFormPanel
              key={editPlace.id}
              initial={editForm}
              existingMedia={editExistingMedia}
              submitLabel="Save changes"
              onCancel={() => {
                setEditPlace(null);
                setEditForm(null);
                setEditExistingMedia([]);
              }}
              onSubmit={async (payload, media) => {
                await updateAdminPlace(editPlace.id, payload);
                await syncPlaceMedia(editPlace.id, media, editExistingMedia.length);
                setEditPlace(null);
                setEditForm(null);
                setEditExistingMedia([]);
                qc.invalidateQueries({ queryKey: ["admin-places-all"] });
              }}
            />
          </div>
        </div>
      )}

      {rejectId && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-dark/50 p-4">
          <div className="card-tactile max-w-md p-6">
            <h3 className="font-semibold text-primary">Rejection reason</h3>
            <textarea
              className="mt-4 w-full rounded-[12px] border border-border bg-surface p-3 text-sm"
              rows={3}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
            />
            <div className="mt-4 flex justify-end gap-2">
              <Button variant="outline" onClick={() => setRejectId(null)}>
                Cancel
              </Button>
              <Button onClick={reject}>Reject place</Button>
            </div>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={!!deleteId}
        title="Delete place?"
        message="This removes the place from discovery. You can add it again later."
        confirmLabel="Delete"
        danger
        onConfirm={confirmDelete}
        onCancel={() => setDeleteId(null)}
      />
    </div>
  );
}
