"use client";

import { useMemo, useState } from "react";
import { useAuthStore } from "@/store/auth-store";
import { demoAdminUsers, type AdminUserRow } from "@/lib/admin/demo-data";
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/admin/confirm-dialog";
import { cn } from "@/lib/utils";

type SortKey = keyof Pick<AdminUserRow, "fullName" | "email" | "joinedAt">;

export default function AdminUsersPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const [rows, setRows] = useState(demoAdminUsers);
  const [search, setSearch] = useState("");
  const [roleFilter, setRoleFilter] = useState("");
  const [selected, setSelected] = useState<Set<string>>(new Set());
  const [detail, setDetail] = useState<AdminUserRow | null>(null);
  const [confirm, setConfirm] = useState<{ id: string; action: "suspend" | "delete" } | null>(null);
  const [sortKey, setSortKey] = useState<SortKey>("fullName");
  const [sortAsc, setSortAsc] = useState(true);

  const filtered = useMemo(() => {
    let list = [...rows];
    if (search) {
      const q = search.toLowerCase();
      list = list.filter((u) => u.fullName.toLowerCase().includes(q) || u.email.toLowerCase().includes(q));
    }
    if (roleFilter) list = list.filter((u) => u.role === roleFilter);
    list.sort((a, b) => {
      const av = String(a[sortKey]);
      const bv = String(b[sortKey]);
      return sortAsc ? av.localeCompare(bv) : bv.localeCompare(av);
    });
    return list;
  }, [rows, search, roleFilter, sortKey, sortAsc]);

  const toggleSort = (key: SortKey) => {
    if (sortKey === key) setSortAsc(!sortAsc);
    else {
      setSortKey(key);
      setSortAsc(true);
    }
  };

  if (!isAdmin) return <p className="text-danger">Admin access required</p>;

  return (
    <div>
      <h1 className="font-display text-2xl font-semibold text-primary">User management</h1>
      <div className="mt-6 flex flex-wrap gap-3">
        <Input placeholder="Search name or email" className="max-w-xs" value={search} onChange={(e) => setSearch(e.target.value)} />
        <select className="rounded-[12px] border border-border bg-surface px-3 py-2 text-sm" value={roleFilter} onChange={(e) => setRoleFilter(e.target.value)}>
          <option value="">All roles</option>
          <option value="TRAVELER">Traveler</option>
          <option value="PARTNER">Partner</option>
        </select>
        {selected.size > 0 && (
          <Button variant="outline" onClick={() => setConfirm({ id: "bulk", action: "suspend" })}>
            Suspend selected ({selected.size})
          </Button>
        )}
      </div>
      <div className="mt-6 overflow-x-auto rounded-[14px] border border-border">
        <table className="w-full min-w-[800px] text-sm">
          <thead className="bg-background text-left text-text-secondary">
            <tr>
              <th className="p-3"><input type="checkbox" onChange={(e) => setSelected(e.target.checked ? new Set(filtered.map((u) => u.id)) : new Set())} /></th>
              <th className="cursor-pointer p-3" onClick={() => toggleSort("fullName")}>Name</th>
              <th className="cursor-pointer p-3" onClick={() => toggleSort("email")}>Email</th>
              <th className="p-3">Role</th>
              <th className="p-3">Subscription</th>
              <th className="p-3">Status</th>
              <th className="cursor-pointer p-3" onClick={() => toggleSort("joinedAt")}>Joined</th>
              <th className="p-3">Actions</th>
            </tr>
          </thead>
          <tbody>
            {filtered.map((u) => (
              <tr key={u.id} className={cn("border-t border-border", u.status === "SUSPENDED" && "bg-danger/5")}>
                <td className="p-3"><input type="checkbox" checked={selected.has(u.id)} onChange={() => setSelected((s) => { const n = new Set(s); if (n.has(u.id)) n.delete(u.id); else n.add(u.id); return n; })} /></td>
                <td className="p-3">
                  <div className="flex items-center gap-2">
                    <span className="flex h-8 w-8 items-center justify-center rounded-full bg-primary/10 text-xs font-bold">{u.fullName.charAt(0)}</span>
                    {u.fullName}
                  </div>
                </td>
                <td className="p-3 text-text-secondary">{u.email}</td>
                <td className="p-3">{u.role}</td>
                <td className="p-3">{u.subscription}</td>
                <td className="p-3">{u.status}</td>
                <td className="p-3">{u.joinedAt}</td>
                <td className="p-3">
                  <Button variant="ghost" size="sm" onClick={() => setDetail(u)}>View</Button>
                  <Button variant="ghost" size="sm" onClick={() => setConfirm({ id: u.id, action: "suspend" })}>Suspend</Button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {detail && (
        <div className="fixed inset-y-0 right-0 z-50 w-full max-w-md border-l border-border bg-surface p-6 shadow-[var(--shadow-elevated)]">
          <h2 className="font-display text-xl font-semibold text-primary">{detail.fullName}</h2>
          <p className="text-sm text-text-secondary">{detail.email}</p>
          <ul className="mt-6 space-y-2 text-sm">
            <li>Trips planned: {detail.tripsPlanned}</li>
            <li>Reviews written: {detail.reviewsWritten}</li>
            <li>Subscription: {detail.subscription}</li>
          </ul>
          <h3 className="mt-6 font-semibold text-primary">Activity log</h3>
          <p className="mt-2 text-sm text-text-secondary">Last login: 2 hours ago · 4 bookings</p>
          <Button className="mt-8 w-full" variant="outline" onClick={() => setDetail(null)}>Close</Button>
        </div>
      )}
      <ConfirmDialog
        open={!!confirm}
        title={confirm?.action === "delete" ? "Delete user?" : "Suspend user?"}
        message="This action will be logged. The user will be notified."
        danger
        confirmLabel="Confirm"
        onCancel={() => setConfirm(null)}
        onConfirm={() => {
          if (confirm?.id === "bulk") {
            setRows((r) => r.map((u) => (selected.has(u.id) ? { ...u, status: "SUSPENDED" as const } : u)));
          } else if (confirm) {
            setRows((r) => r.map((u) => (u.id === confirm.id ? { ...u, status: "SUSPENDED" as const } : u)));
          }
          setConfirm(null);
        }}
      />
    </div>
  );
}
