"use client";

import { useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Pencil, Plus, Trash2 } from "lucide-react";
import {
  createCategory,
  deleteCategory,
  listAdminCategories,
  updateCategory,
  type Category,
  type CategoryPayload,
} from "@/lib/api/places";
import { useAuthStore } from "@/store/auth-store";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { ConfirmDialog } from "@/components/admin/confirm-dialog";
import { cn } from "@/lib/utils";

const emptyPayload = (): CategoryPayload => ({
  name: "",
  description: "",
  iconUrl: "",
  active: true,
});

export default function AdminCategoriesPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const qc = useQueryClient();
  const [editing, setEditing] = useState<Category | null>(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState<CategoryPayload>(emptyPayload());
  const [deleteId, setDeleteId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ["admin-categories"],
    queryFn: () => listAdminCategories(),
    enabled: isAdmin,
  });

  const categories = data?.data ?? [];

  const openCreate = () => {
    setForm(emptyPayload());
    setEditing(null);
    setCreating(true);
    setError(null);
  };

  const openEdit = (c: Category) => {
    setForm({
      name: c.name,
      description: c.description ?? "",
      iconUrl: c.iconUrl ?? "",
      active: c.active !== false,
    });
    setEditing(c);
    setCreating(false);
    setError(null);
  };

  const closeForm = () => {
    setCreating(false);
    setEditing(null);
    setForm(emptyPayload());
  };

  const save = async () => {
    if (!form.name.trim()) {
      setError("Name is required");
      return;
    }
    setError(null);
    try {
      if (editing) {
        await updateCategory(editing.id, form);
      } else {
        await createCategory(form);
      }
      closeForm();
      qc.invalidateQueries({ queryKey: ["admin-categories"] });
      qc.invalidateQueries({ queryKey: ["categories"] });
    } catch {
      setError("Could not save category");
    }
  };

  const confirmDelete = async () => {
    if (!deleteId) return;
    await deleteCategory(deleteId);
    setDeleteId(null);
    qc.invalidateQueries({ queryKey: ["admin-categories"] });
    qc.invalidateQueries({ queryKey: ["categories"] });
  };

  if (!isAdmin) return <p className="text-danger">Admin access required</p>;

  return (
    <div>
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-semibold text-primary">Categories</h1>
          <p className="mt-1 text-sm text-text-secondary">
            Manage place types (temples, treks, beaches, etc.)
          </p>
        </div>
        <Button onClick={openCreate}>
          <Plus className="mr-2 h-4 w-4" />
          Add category
        </Button>
      </div>

      {(creating || editing) && (
        <div className="card-tactile mt-6 space-y-4 p-6">
          <h2 className="font-semibold text-primary">{editing ? "Edit category" : "New category"}</h2>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label>Name</Label>
              <Input
                value={form.name}
                onChange={(e) => setForm((f) => ({ ...f, name: e.target.value }))}
              />
            </div>
            <div>
              <Label>Icon URL (optional)</Label>
              <Input
                value={form.iconUrl ?? ""}
                onChange={(e) => setForm((f) => ({ ...f, iconUrl: e.target.value }))}
              />
            </div>
            <div className="sm:col-span-2">
              <Label>Description</Label>
              <textarea
                className="mt-1 w-full rounded-[12px] border border-border bg-surface p-3 text-sm"
                rows={2}
                value={form.description ?? ""}
                onChange={(e) => setForm((f) => ({ ...f, description: e.target.value }))}
              />
            </div>
          </div>
          <label className="flex items-center gap-2 text-sm">
            <input
              type="checkbox"
              checked={form.active !== false}
              onChange={(e) => setForm((f) => ({ ...f, active: e.target.checked }))}
            />
            Active (visible in filters)
          </label>
          {error && <p className="text-sm text-danger">{error}</p>}
          <div className="flex gap-2">
            <Button onClick={save}>Save</Button>
            <Button variant="outline" onClick={closeForm}>
              Cancel
            </Button>
          </div>
        </div>
      )}

      {isLoading && <p className="mt-8 text-text-secondary">Loading…</p>}
      <div className="mt-8 overflow-hidden rounded-[14px] border border-border">
        <table className="w-full text-left text-sm">
          <thead className="bg-background text-text-secondary">
            <tr>
              <th className="px-4 py-3 font-medium">Name</th>
              <th className="px-4 py-3 font-medium">Slug</th>
              <th className="px-4 py-3 font-medium">Status</th>
              <th className="px-4 py-3 font-medium text-right">Actions</th>
            </tr>
          </thead>
          <tbody>
            {categories.map((c) => (
              <tr key={c.id} className="border-t border-border">
                <td className="px-4 py-3 font-medium text-primary">{c.name}</td>
                <td className="px-4 py-3 text-text-secondary">{c.slug}</td>
                <td className="px-4 py-3">
                  <span
                    className={cn(
                      "rounded-full px-2 py-0.5 text-xs font-medium",
                      c.active !== false ? "bg-success/15 text-success" : "bg-border text-text-secondary"
                    )}
                  >
                    {c.active !== false ? "Active" : "Inactive"}
                  </span>
                </td>
                <td className="px-4 py-3 text-right">
                  <button
                    type="button"
                    className="mr-2 inline-flex rounded-lg p-2 hover:bg-background"
                    onClick={() => openEdit(c)}
                    aria-label="Edit"
                  >
                    <Pencil className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    className="inline-flex rounded-lg p-2 text-danger hover:bg-danger/10"
                    onClick={() => setDeleteId(c.id)}
                    aria-label="Delete"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {categories.length === 0 && !isLoading && (
          <p className="p-8 text-center text-text-secondary">No categories yet.</p>
        )}
      </div>

      <ConfirmDialog
        open={!!deleteId}
        title="Delete category?"
        message="Places linked to this category may need to be updated. This cannot be undone."
        confirmLabel="Delete"
        danger
        onConfirm={confirmDelete}
        onCancel={() => setDeleteId(null)}
      />
    </div>
  );
}
