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

export const ADMIN_PERIODS = [
  { id: "DAYS_7", label: "7 days" },
  { id: "DAYS_30", label: "30 days" },
  { id: "DAYS_90", label: "90 days" },
] as const;
