"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { Bell } from "lucide-react";
import { useAuthStore } from "@/store/auth-store";
import { notificationsUnreadCount } from "@/lib/api/notifications";
import { cn } from "@/lib/utils";

export function NotificationsLink() {
  const pathname = usePathname() ?? "";
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const active = pathname.startsWith("/notifications");

  const { data } = useQuery({
    queryKey: ["notifications-unread"],
    queryFn: () => notificationsUnreadCount(),
    enabled: isAuthenticated,
    refetchInterval: 60_000,
    refetchOnWindowFocus: true,
  });

  const count = data?.data?.count ?? 0;

  return (
    <Link
      href="/notifications"
      className={cn(
        "relative flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors",
        active ? "text-[#D4A853]" : "text-white/45 hover:text-white"
      )}
    >
      <span className="relative">
        <Bell className="h-[17px] w-[17px] shrink-0" strokeWidth={1.75} />
        {count > 0 && (
          <span className="absolute -right-1.5 -top-1.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-red-500 px-1 text-[9px] font-bold text-white">
            {count > 9 ? "9+" : count}
          </span>
        )}
      </span>
      Notifications
    </Link>
  );
}
