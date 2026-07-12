import { bookingApi } from "@/lib/api/bookings";
import type { ApiResponse } from "@/lib/types";
import type { PageResult } from "@/lib/api/bookings";

export interface PartnerDashboard {
  totalListings: number;
  activeListings: number;
  pendingApprovalListings: number;
  totalBookings: number;
  monthlyEarnings: number;
  averageRating: number | null;
  occupancyRate: number;
  recentBookings: PartnerBookingApi[];
  recentReviews: PartnerReview[];
}

export interface PartnerBookingApi {
  id: string;
  status: string;
  totalAmount: number;
  currency: string;
  checkIn: string;
  checkOut: string;
  guestCount: number;
  notes?: string;
  guestUserId?: string;
  guestName?: string;
  items?: { inventoryName?: string; inventoryId?: string }[];
}

export interface PartnerAnalytics {
  monthlyRevenue: number;
  previousMonthRevenue: number;
  revenueChangePercent: number;
  bookingTrends: { periodStart: string; bookingCount: number; revenue: number }[];
  occupancyTrend: { periodStart: string; bookingCount: number; revenue: number }[];
  popularListings: { inventoryId: string; name: string; bookingCount: number; revenue: number }[];
  averageBookingValue: number;
  conversionRate: number;
  revenueByListing: Record<string, number>;
  monthlyComparison: {
    currentMonthRevenue: number;
    previousMonthRevenue: number;
    currentMonthBookings: number;
    previousMonthBookings: number;
    revenueChangePercent: number;
    bookingChangePercent: number;
  };
}

export interface PartnerEarnings {
  totalEarnings: number;
  pendingPayouts: number;
  completedPayouts: number;
  monthlyBreakdown: { month: string; amount: number }[];
  transactions: PageResult<{
    id: string;
    type: string;
    amount: number;
    currency: string;
    status: string;
    description: string;
    createdAt: string;
  }>;
}

export interface PartnerReview {
  id: string;
  inventoryId: string;
  listingName: string;
  guestUserId: string;
  guestName: string;
  guestEmail?: string;
  rating: number;
  title?: string;
  comment?: string;
  partnerReply?: string;
  partnerRepliedAt?: string;
  createdAt: string;
}

export interface PartnerSettings {
  fullName?: string;
  email?: string;
  businessName?: string;
  gstNumber?: string;
  bankAccountName?: string;
  bankAccountNumber?: string;
  bankIfsc?: string;
  bankName?: string;
  upiId?: string;
  contactEmail?: string;
  contactPhone?: string;
  profileImageUrl?: string;
  notifyBookings: boolean;
  notifyReviews: boolean;
  notifyPayouts: boolean;
  notifyMarketing: boolean;
  updatedAt?: string;
}

export interface SupportTicket {
  id: string;
  subject: string;
  category: string;
  priority: string;
  status: string;
  messages: { id: string; senderId: string; content: string; createdAt: string }[];
  attachments: { id: string; fileUrl: string; fileName: string; contentType?: string }[];
  createdAt: string;
  updatedAt: string;
}

export async function getPartnerDashboard() {
  const { data } = await bookingApi.get<ApiResponse<PartnerDashboard>>("/api/v1/partner/dashboard");
  return data;
}

export async function listPartnerListings(params?: {
  page?: number;
  limit?: number;
  search?: string;
  status?: string;
  city?: string;
  category?: string;
}) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<unknown>>>("/api/v1/partner/listings", { params });
  return data;
}

export async function listPartnerBookingsApi(params?: {
  page?: number;
  limit?: number;
  status?: string;
  search?: string;
}) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<PartnerBookingApi>>>(
    "/api/v1/partner/bookings",
    { params }
  );
  return data;
}

export async function updatePartnerBookingStatus(id: string, status: string, reason?: string) {
  const { data } = await bookingApi.patch<ApiResponse<PartnerBookingApi>>(
    `/api/v1/partner/bookings/${id}/status`,
    { status, reason }
  );
  return data;
}

export async function getPartnerAnalytics(from?: string, to?: string) {
  const { data } = await bookingApi.get<ApiResponse<PartnerAnalytics>>("/api/v1/partner/analytics", {
    params: { from, to },
  });
  return data;
}

export async function getPartnerEarnings(page = 0, limit = 20) {
  const { data } = await bookingApi.get<ApiResponse<PartnerEarnings>>("/api/v1/partner/earnings", {
    params: { page, limit },
  });
  return data;
}

export async function listPartnerReviews(params?: { page?: number; limit?: number }) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<PartnerReview>>>(
    "/api/v1/partner/reviews",
    { params }
  );
  return data;
}

export async function replyToPartnerReview(reviewId: string, reply: string) {
  const { data } = await bookingApi.post<ApiResponse<PartnerReview>>(
    `/api/v1/partner/reviews/${reviewId}/reply`,
    { reply }
  );
  return data;
}

export async function getPartnerSettings() {
  const { data } = await bookingApi.get<ApiResponse<PartnerSettings>>("/api/v1/partner/settings");
  return data;
}

export async function updatePartnerSettings(payload: Partial<PartnerSettings> & {
  currentPassword?: string;
  newPassword?: string;
}) {
  const { data } = await bookingApi.put<ApiResponse<PartnerSettings>>("/api/v1/partner/settings", payload);
  return data;
}

export async function uploadPartnerProfileImage(file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PartnerSettings>>(
    "/api/v1/partner/settings/profile-image",
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function createSupportTicket(payload: {
  subject: string;
  category: string;
  priority?: string;
  message: string;
}) {
  const { data } = await bookingApi.post<ApiResponse<SupportTicket>>("/api/v1/partner/support/ticket", payload);
  return data;
}

export async function listSupportTickets(params?: { page?: number; limit?: number }) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<SupportTicket>>>(
    "/api/v1/partner/support/tickets",
    { params }
  );
  return data;
}

export async function getPartnerChats() {
  const { data } = await bookingApi.get<
    ApiResponse<{ id: string; title: string; unreadCount: number; lastMessage?: string; lastMessageAt?: string }[]>
  >("/api/v1/partner/chats");
  return data;
}

export async function getPartnerCalendar(from: string, to: string) {
  const { data } = await bookingApi.get<ApiResponse<PartnerCalendarEvent[]>>("/api/v1/partner/calendar", {
    params: { from, to },
  });
  return data;
}

export interface PartnerCalendarEvent {
  id: string;
  vertical: string;
  title: string;
  status: string;
  allDay: boolean;
  startDate?: string;
  endDate?: string;
  startAt?: string;
  endAt?: string;
  bookingId?: string;
  tripId?: string;
  resourceId?: string;
  resourceName?: string;
  href?: string;
}

export async function getOrCreatePartnerAdminChat() {
  const { data } = await bookingApi.post<ApiResponse<{ id: string; title: string }>>("/api/v1/partner/chats/admin");
  return data;
}

export async function getPartnerChatMessages(roomId: string, page = 0, limit = 50) {
  const { data } = await bookingApi.get<
    ApiResponse<PageResult<{ id: string; content: string; senderId: string; createdAt: string; readAt?: string }>>
  >(`/api/v1/partner/chats/${roomId}/messages`, { params: { page, limit } });
  return data;
}

export async function sendPartnerChatMessage(roomId: string, content: string) {
  const { data } = await bookingApi.post(`/api/v1/partner/chats/${roomId}/messages`, { content });
  return data;
}

export async function suggestPlace(payload: {
  name: string;
  city: string;
  address?: string;
  state?: string;
  description?: string;
  estimatedPrice?: number;
  contactNumber?: string;
  images?: string[];
}) {
  const { data } = await bookingApi.post("/api/v1/partner/suggest-place", payload);
  return data;
}
