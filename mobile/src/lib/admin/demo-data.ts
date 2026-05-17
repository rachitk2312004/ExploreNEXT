export interface AdminUserRow {
  id: string;
  fullName: string;
  email: string;
  role: string;
  subscription: string;
  status: "ACTIVE" | "SUSPENDED";
  joinedAt: string;
  tripsPlanned: number;
  reviewsWritten: number;
}

export interface ActivityItem {
  id: string;
  type: "user" | "booking" | "partner" | "place" | "report" | "success" | "warning";
  message: string;
  time: string;
}

export function demoAdminUsers(): AdminUserRow[] {
  return [
    { id: "u1", fullName: "Priya Sharma", email: "priya@example.com", role: "TRAVELER", subscription: "PREMIUM", status: "ACTIVE", joinedAt: "2025-11-02", tripsPlanned: 4, reviewsWritten: 12 },
    { id: "u2", fullName: "Rahul Mehta", email: "rahul@example.com", role: "TRAVELER", subscription: "FREE", status: "ACTIVE", joinedAt: "2026-01-15", tripsPlanned: 1, reviewsWritten: 2 },
    { id: "u3", fullName: "Valley Stays", email: "partner@valley.com", role: "PARTNER", subscription: "N/A", status: "ACTIVE", joinedAt: "2025-09-20", tripsPlanned: 0, reviewsWritten: 0 },
    { id: "u4", fullName: "Spam Bot", email: "spam@bad.com", role: "TRAVELER", subscription: "FREE", status: "SUSPENDED", joinedAt: "2026-03-01", tripsPlanned: 0, reviewsWritten: 45 },
    { id: "u5", fullName: "Ananya Iyer", email: "ananya@example.com", role: "TRAVELER", subscription: "PREMIUM", status: "ACTIVE", joinedAt: "2026-02-10", tripsPlanned: 2, reviewsWritten: 8 },
  ];
}

export function demoActivityFeed(): ActivityItem[] {
  return [
    { id: "a1", type: "partner", message: "New partner application — Mountain Bikes Co.", time: "2 min ago" },
    { id: "a2", type: "success", message: "Place approved — Bhrigu Lake", time: "8 min ago" },
    { id: "a3", type: "warning", message: "User flagged — inappropriate review text", time: "15 min ago" },
    { id: "a4", type: "booking", message: "Booking confirmed — Manali Homestay ₹4,200", time: "22 min ago" },
    { id: "a5", type: "user", message: "New user registered: Vikram Singh", time: "35 min ago" },
  ];
}

export const ADMIN_PERIODS = [
  { value: "DAYS_7", label: "7D" },
  { value: "DAYS_30", label: "1M" },
  { value: "MONTHS_6", label: "6M" },
  { value: "YEAR_1", label: "1Y" },
  { value: "ALL", label: "All" },
];
