"use client";

import { useAuthStore } from "@/store/auth-store";

export default function AdminUsersPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));

  if (!isAdmin) return <p className="text-danger">Admin access required</p>;

  return (
    <div>
      <h1 className="font-display text-2xl font-semibold text-primary">User management</h1>
      <div className="mt-8 rounded-[14px] border border-border bg-surface p-8 text-center">
        <p className="font-medium text-primary">User directory unavailable</p>
        <p className="mt-2 text-sm text-text-secondary">
          Listing and suspending users from this screen is not available yet. Use authenticated
          admin APIs when provisioned, or contact platform operations for account actions.
        </p>
      </div>
    </div>
  );
}
