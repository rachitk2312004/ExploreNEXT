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
  type: string;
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
    { id: "a1", type: "user", message: "New user registered: Vikram Singh", time: "2 min ago" },
    { id: "a2", type: "booking", message: "Booking confirmed — Manali Homestay ₹4,200", time: "8 min ago" },
    { id: "a3", type: "partner", message: "Partner application: Himalayan Cabs", time: "15 min ago" },
    { id: "a4", type: "place", message: "Hidden gem submitted: Secret Waterfall", time: "22 min ago" },
    { id: "a5", type: "report", message: "Post reported for spam", time: "35 min ago" },
  ];
}

export const TOP_DESTINATIONS = [
  { name: "Manali", trips: 842 },
  { name: "Goa", trips: 710 },
  { name: "Rishikesh", trips: 520 },
  { name: "Jaipur", trips: 480 },
  { name: "Leh", trips: 390 },
  { name: "Shimla", trips: 360 },
  { name: "Udaipur", trips: 310 },
  { name: "Munnar", trips: 280 },
  { name: "Darjeeling", trips: 240 },
  { name: "Hampi", trips: 195 },
];
