"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { adminListCoupons } from "@/lib/api/finance";

export default function AdminFinanceCouponsPage() {
  const { data, isLoading } = useQuery({
    queryKey: ["admin-coupons"],
    queryFn: () => adminListCoupons(0, 50),
  });

  const coupons = data?.data?.content ?? [];

  return (
    <div>
      <Link href="/admin/finance" className="text-sm text-white/50 hover:text-white">← Finance</Link>
      <h1 className="mt-4 font-display text-2xl font-bold text-white">Coupon management</h1>
      {isLoading && <p className="mt-8 text-white/50">Loading…</p>}
      <ul className="mt-8 space-y-2">
        {coupons.map((c) => (
          <li key={c.id} className="rounded-xl border border-white/10 bg-white/5 px-4 py-3 text-sm">
            <div className="flex justify-between">
              <span className="font-mono font-semibold text-[#D4A853]">{c.code}</span>
              <span className={c.active ? "text-green-400" : "text-white/40"}>{c.active ? "Active" : "Inactive"}</span>
            </div>
            <p className="mt-1 text-white/50">
              {c.scope} · Used {c.usageCount}{c.usageLimit ? `/${c.usageLimit}` : ""}
              {c.percentOff ? ` · ${c.percentOff}% off` : c.flatOff ? ` · ₹${c.flatOff} off` : ""}
            </p>
          </li>
        ))}
        {!isLoading && !coupons.length && <li className="text-white/40">No coupons configured</li>}
      </ul>
    </div>
  );
}
