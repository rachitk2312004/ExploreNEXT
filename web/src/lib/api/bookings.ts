import axios from "axios";
import type { ApiResponse } from "@/lib/types";
import { attachForbiddenHandler } from "@/lib/api/axios-auth";
import { attachAuthInterceptors } from "@/lib/api/attach-auth";
import { listPartnerBookingsApi, type PartnerBookingApi } from "@/lib/api/partner";

const BOOKING_API = process.env.NEXT_PUBLIC_BOOKING_API_URL ?? "http://localhost:8083";

export const bookingApi = axios.create({ baseURL: BOOKING_API });
attachForbiddenHandler(bookingApi);
attachAuthInterceptors(bookingApi);

export type PartnerType =
  | "HOTEL_OWNER"
  | "HOSTEL_OWNER"
  | "LOCAL_HOUSE_OWNER"
  | "TAXI_OWNER"
  | "BUS_OWNER"
  | "BIKE_RENTAL_OWNER"
  | "CAR_RENTAL_OWNER";

export type DocumentType =
  | "BUSINESS_LICENSE"
  | "ID_PROOF"
  | "TAX_REGISTRATION"
  | "BANK_STATEMENT"
  | "VEHICLE_REGISTRATION"
  | "INSURANCE"
  | "OTHER";

export type PartnerStatus = "PENDING" | "APPROVED" | "REJECTED" | "SUSPENDED";

export interface InventoryCard {
  id: string;
  name: string;
  slug?: string;
  inventoryType: string;
  status: string;
  city: string;
  state?: string;
  basePrice: number;
  currency: string;
  capacity: number;
  description?: string;
  thumbnailUrl?: string;
}

export interface InventoryDetail extends InventoryCard {
  description?: string;
  amenities?: string;
  media?: { url: string; type: string }[];
  availability?: { slotStart: string; slotEnd: string; totalUnits: number; bookedUnits: number }[];
}

export interface BookingItem {
  id?: string;
  inventoryId?: string;
  inventoryName?: string;
  quantity?: number;
  unitPrice?: number;
  subtotal?: number;
}

export interface BookingDetail {
  id: string;
  status: string;
  totalAmount: number;
  currency: string;
  checkIn: string;
  checkOut: string;
  guestCount: number;
  notes?: string;
  confirmedAt?: string;
  items?: BookingItem[];
}

export type BookingSummary = BookingDetail;

export interface PageResult<T> {
  content: T[];
  totalElements: number;
}

export interface PartnerStatusHistoryEntry {
  id: string;
  fromStatus?: string;
  toStatus: string;
  note?: string;
  actorRole?: string;
  createdAt?: string;
}

export interface PartnerProfile {
  id: string;
  businessName: string;
  partnerType: PartnerType | string;
  status: PartnerStatus | string;
  city?: string;
  state?: string;
  contactEmail?: string;
  contactPhone?: string;
  description?: string;
  website?: string;
  panNumber?: string;
  taxId?: string;
  mapsLink?: string;
  rejectionReason?: string;
  latestNote?: string;
  canPublish?: boolean;
  submittedAt?: string;
  approvedAt?: string;
  createdAt?: string;
  statusHistory?: PartnerStatusHistoryEntry[];
}

export interface PartnerRegisterPayload {
  businessName: string;
  partnerType: PartnerType;
  contactEmail: string;
  contactPhone?: string;
  addressLine1?: string;
  city?: string;
  state?: string;
  country?: string;
  postalCode?: string;
  taxId?: string;
  panNumber?: string;
  description?: string;
  website?: string;
  latitude?: number;
  longitude?: number;
  mapsLink?: string;
  termsAccepted: boolean;
}

export interface AnalyticsData {
  totalRevenue: number;
  confirmedBookings: number;
  cancelledBookings: number;
  occupancyRate: number;
  trends?: { periodStart: string; bookingCount: number; revenue: number }[];
}

export interface AvailabilityCheck {
  inventoryId: string;
  available: boolean;
  availableUnits: number;
  estimatedTotal: number;
  message?: string;
}

export interface PartnerBookingRow {
  id: string;
  guestName: string;
  guestInitials: string;
  checkIn: string;
  checkOut: string;
  totalAmount: number;
  status: string;
  inventoryName: string;
  paymentStatus: "PAID" | "PENDING" | "REFUNDED";
  idVerified: boolean;
  specialRequests?: string;
}

export async function searchInventories(params: {
  city?: string;
  type?: string;
  page?: number;
  minPrice?: number;
  maxPrice?: number;
}) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<InventoryCard>>>(
    "/api/v1/inventories/search",
    { params }
  );
  return data;
}

export async function getInventory(id: string) {
  const { data } = await bookingApi.get<ApiResponse<InventoryDetail>>(`/api/v1/inventories/${id}`);
  return data;
}

export async function checkAvailability(payload: {
  inventoryId: string;
  checkIn: string;
  checkOut: string;
  quantity?: number;
}) {
  const { data } = await bookingApi.post<ApiResponse<AvailabilityCheck>>(
    "/api/v1/bookings/check-availability",
    payload
  );
  return data;
}

export async function reserveBooking(payload: {
  inventoryId: string;
  checkIn: string;
  checkOut: string;
  quantity?: number;
  guestCount?: number;
  notes?: string;
}) {
  const { data } = await bookingApi.post<ApiResponse<BookingDetail>>("/api/v1/bookings/reserve", payload);
  return data;
}

export async function confirmBooking(id: string, transactionRef?: string) {
  const { data } = await bookingApi.post<ApiResponse<BookingDetail>>(`/api/v1/bookings/${id}/confirm`, {
    paymentMethod: "RAZORPAY",
    transactionRef: transactionRef ?? `PAY-${Date.now()}`,
  });
  return data;
}

export async function cancelBooking(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<BookingDetail>>(`/api/v1/bookings/${id}/cancel`, { reason });
  return data;
}

export async function getBooking(id: string) {
  const { data } = await bookingApi.get<ApiResponse<BookingDetail>>(`/api/v1/bookings/${id}`);
  return data;
}

export async function bookingHistory(page = 0) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<BookingDetail>>>(
    "/api/v1/bookings/history",
    { params: { page } }
  );
  return data;
}

export async function registerPartner(payload: PartnerRegisterPayload) {
  const { data } = await bookingApi.post<ApiResponse<PartnerProfile>>("/api/v1/partners/register", payload);
  return data;
}

export async function getPartnerProfile() {
  const { data } = await bookingApi.get<ApiResponse<PartnerProfile>>("/api/v1/partners/me");
  return data;
}

export async function resubmitPartner() {
  const { data } = await bookingApi.post<ApiResponse<PartnerProfile>>("/api/v1/partners/resubmit");
  return data;
}

export async function uploadPartnerDocument(partnerId: string, file: File, type: DocumentType) {
  const form = new FormData();
  form.append("file", file);
  form.append("type", type);
  const { data } = await bookingApi.post<ApiResponse<void>>(
    `/api/v1/partners/${partnerId}/documents`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function getAnalytics(period = "30_DAYS") {
  const { data } = await bookingApi.get<ApiResponse<AnalyticsData>>("/api/v1/analytics", { params: { period } });
  return data;
}

export async function listPartnerInventories(page = 0, size = 100) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<InventoryCard>>>(
    "/api/v1/inventories/mine",
    { params: { page, size } }
  );
  if (!data.success) {
    throw new Error(data.message || "Failed to load inventory");
  }
  const pageData = data.data;
  const content = pageData?.content ?? [];
  return {
    ...data,
    data: {
      content,
      totalElements: pageData?.totalElements ?? content.length,
    },
  };
}

export function inventoryDetailToCard(d: InventoryDetail): InventoryCard {
  return {
    id: String(d.id),
    name: d.name,
    slug: d.slug,
    inventoryType: d.inventoryType,
    status: d.status,
    city: d.city,
    state: d.state,
    basePrice: Number(d.basePrice),
    currency: d.currency,
    capacity: d.capacity,
    description: d.description,
    thumbnailUrl: d.thumbnailUrl,
  };
}

export async function createInventory(payload: Record<string, unknown>) {
  const { data } = await bookingApi.post<ApiResponse<InventoryDetail>>("/api/v1/inventories", payload);
  if (!data.success || !data.data) {
    throw new Error(data.message || "Failed to create inventory");
  }
  return data;
}

export async function updateInventory(id: string, payload: Record<string, unknown>) {
  const { data } = await bookingApi.put<ApiResponse<InventoryDetail>>(`/api/v1/inventories/${id}`, payload);
  return data;
}

export async function deleteInventory(id: string) {
  const { data } = await bookingApi.delete<ApiResponse<void>>(`/api/v1/inventories/${id}`);
  return data;
}

export async function uploadInventoryMedia(id: string, file: File, order = 0) {
  const form = new FormData();
  form.append("file", file);
  form.append("order", String(order));
  const { data } = await bookingApi.post(`/api/v1/inventories/${id}/media`, form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}

/** Map API booking to UI row */
function toPartnerBookingRow(b: PartnerBookingApi): PartnerBookingRow {
  const name = b.guestName ?? "Guest";
  const initials = name
    .split(" ")
    .map((w) => w[0])
    .join("")
    .slice(0, 2)
    .toUpperCase();
  return {
    id: b.id,
    guestName: name,
    guestInitials: initials,
    checkIn: b.checkIn?.slice(0, 10) ?? "",
    checkOut: b.checkOut?.slice(0, 10) ?? "",
    totalAmount: Number(b.totalAmount),
    status: b.status,
    inventoryName: b.items?.[0]?.inventoryName ?? "Listing",
    paymentStatus: b.status === "CANCELLED" ? "REFUNDED" : b.status === "PENDING" ? "PENDING" : "PAID",
    idVerified: true,
    specialRequests: b.notes,
  };
}

export async function listPartnerBookings(status?: string): Promise<ApiResponse<PartnerBookingRow[]>> {
  const res = await listPartnerBookingsApi({ limit: 100, status: status && status !== "All" ? status : undefined });
  const rows = (res.data?.content ?? []).map(toPartnerBookingRow);
  return {
    success: res.success,
    message: res.message,
    data: rows,
    timestamp: res.timestamp ?? new Date().toISOString(),
  };
}

export async function getChatRooms() {
  try {
    const { data } = await bookingApi.get<ApiResponse<{ id: string; title: string; unreadCount: number }[]>>(
      "/api/v1/messages/rooms"
    );
    return data;
  } catch (e: unknown) {
    const status = (e as { response?: { status?: number } })?.response?.status;
    if (status === 404 || status === 403) {
      return {
        success: true,
        message: "Booking service unavailable",
        data: [] as { id: string; title: string; unreadCount: number }[],
        timestamp: new Date().toISOString(),
      };
    }
    throw e;
  }
}

export async function getOrCreatePartnerAdminRoom() {
  const { data } = await bookingApi.post<ApiResponse<{ id: string; title: string }>>(
    "/api/v1/messages/rooms/partner-admin"
  );
  return data;
}

export async function getMessages(roomId: string) {
  const { data } = await bookingApi.get<
    ApiResponse<PageResult<{ id: string; content: string; senderId: string; createdAt: string; readAt?: string }>>
  >(`/api/v1/messages/rooms/${roomId}`);
  return data;
}

export async function sendMessage(roomId: string, content: string) {
  const { data } = await bookingApi.post(`/api/v1/messages/rooms/${roomId}`, { content });
  return data;
}

export type AdminPartnerTabStatus = "PENDING" | "UNDER_REVIEW" | "APPROVED" | "REJECTED" | "SUSPENDED";

export async function listAdminPartners(status: AdminPartnerTabStatus, page = 0, size = 50) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<PartnerProfile>>>(
    "/api/v1/admin/partners",
    { params: { status, page, size } }
  );
  return data;
}

export async function listPendingPartners(page = 0) {
  return listAdminPartners("PENDING", page);
}

export async function approvePartner(partnerId: string) {
  const { data } = await bookingApi.post<ApiResponse<PartnerProfile>>(
    `/api/v1/admin/partners/${partnerId}/approve`
  );
  return data;
}

export async function rejectPartner(partnerId: string, rejectionReason: string) {
  const { data } = await bookingApi.post<ApiResponse<PartnerProfile>>(
    `/api/v1/admin/partners/${partnerId}/reject`,
    { rejectionReason }
  );
  return data;
}

export async function suspendPartner(partnerId: string) {
  const { data } = await bookingApi.post<ApiResponse<PartnerProfile>>(
    `/api/v1/admin/partners/${partnerId}/suspend`
  );
  return data;
}

export async function markPartnerUnderReview(partnerId: string) {
  const { data } = await bookingApi.post<ApiResponse<PartnerProfile>>(
    `/api/v1/admin/partners/${partnerId}/review`
  );
  return data;
}

export async function requestPartnerDocuments(partnerId: string, note: string) {
  const { data } = await bookingApi.post<ApiResponse<PartnerProfile>>(
    `/api/v1/admin/partners/${partnerId}/request-documents`,
    { note }
  );
  return data;
}

export async function getPartnerStatusHistory(partnerId: string) {
  const { data } = await bookingApi.get<ApiResponse<PartnerStatusHistoryEntry[]>>(
    `/api/v1/admin/partners/${partnerId}/history`
  );
  return data;
}
