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
