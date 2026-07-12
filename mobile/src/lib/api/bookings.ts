export { bookingClient } from "./booking-client";
import { bookingClient } from "./booking-client";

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
  thumbnailUrl?: string;
  amenities?: string;
}

export interface InventoryDetail extends InventoryCard {
  description?: string;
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

export interface PageResult<T> {
  content: T[];
  totalElements: number;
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
  createdAt?: string;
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
  guestEmail?: string | null;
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
  const { data } = await bookingClient.get("/api/v1/inventories/search", { params });
  return (data.data?.content ?? []) as InventoryCard[];
}

export async function getInventory(id: string) {
  const { data } = await bookingClient.get(`/api/v1/inventories/${id}`);
  return data.data as InventoryDetail;
}

export async function checkAvailability(payload: {
  inventoryId: string;
  checkIn: string;
  checkOut: string;
  quantity?: number;
}) {
  const { data } = await bookingClient.post("/api/v1/bookings/check-availability", payload);
  return data.data as AvailabilityCheck;
}

export async function reserveBooking(payload: {
  inventoryId: string;
  checkIn: string;
  checkOut: string;
  quantity?: number;
  guestCount?: number;
  notes?: string;
}) {
  const { data } = await bookingClient.post("/api/v1/bookings/reserve", payload);
  return data.data as BookingDetail;
}

export async function confirmBooking(id: string, transactionRef?: string) {
  const { data } = await bookingClient.post(`/api/v1/bookings/${id}/confirm`, {
    paymentMethod: "RAZORPAY",
    transactionRef: transactionRef ?? `PAY-${Date.now()}`,
  });
  return data.data as BookingDetail;
}

export async function cancelBooking(id: string, reason?: string) {
  const { data } = await bookingClient.post(`/api/v1/bookings/${id}/cancel`, { reason });
  return data.data as BookingDetail;
}

export async function getBooking(id: string) {
  const { data } = await bookingClient.get(`/api/v1/bookings/${id}`);
  return data.data as BookingDetail;
}

export async function bookingHistory(page = 0) {
  const { data } = await bookingClient.get("/api/v1/bookings/history", { params: { page } });
  return (data.data?.content ?? []) as BookingDetail[];
}

export async function registerPartner(payload: PartnerRegisterPayload) {
  const { data } = await bookingClient.post("/api/v1/partners/register", payload);
  return data.data as PartnerProfile;
}

export async function getPartnerProfile() {
  const { data } = await bookingClient.get("/api/v1/partners/me");
  return data.data as PartnerProfile;
}

export async function uploadPartnerDocument(
  partnerId: string,
  uri: string,
  name: string,
  mime: string,
  type: DocumentType
) {
  const form = new FormData();
  form.append("file", { uri, name, type: mime } as never);
  form.append("type", type);
  await bookingClient.post(`/api/v1/partners/${partnerId}/documents`, form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
}

export async function getAnalytics(period = "30_DAYS") {
  const { data } = await bookingClient.get("/api/v1/analytics", { params: { period } });
  return data.data as AnalyticsData;
}

export async function listPartnerInventories(page = 0) {
  const { data } = await bookingClient.get("/api/v1/inventories/mine", { params: { page } });
  return (data.data?.content ?? []) as InventoryCard[];
}

export async function createInventory(payload: Record<string, unknown>) {
  const { data } = await bookingClient.post("/api/v1/inventories", payload);
  return data.data as InventoryDetail;
}

export async function updateInventory(id: string, payload: Record<string, unknown>) {
  const { data } = await bookingClient.put(`/api/v1/inventories/${id}`, payload);
  return data.data as InventoryDetail;
}

export async function deleteInventory(id: string) {
  await bookingClient.delete(`/api/v1/inventories/${id}`);
}

export async function listPartnerBookings(): Promise<PartnerBookingRow[]> {
  const { data } = await bookingClient.get("/api/v1/partner/bookings", { params: { limit: 100 } });
  const content = (data.data?.content ?? []) as {
    id: string;
    status: string;
    totalAmount: number;
    checkIn: string;
    checkOut: string;
    guestName?: string;
    guestEmail?: string;
    notes?: string;
    items?: { inventoryName?: string }[];
  }[];
  return content.map((b) => {
    const name = b.guestName ?? "Guest";
    return {
      id: b.id,
      guestName: name,
      guestEmail: b.guestEmail ?? null,
      guestInitials: name.split(" ").map((w) => w[0]).join("").slice(0, 2).toUpperCase(),
      checkIn: b.checkIn?.slice(0, 10) ?? "",
      checkOut: b.checkOut?.slice(0, 10) ?? "",
      totalAmount: Number(b.totalAmount),
      status: b.status,
      inventoryName: b.items?.[0]?.inventoryName ?? "Listing",
      paymentStatus: b.status === "CANCELLED" ? "REFUNDED" : b.status === "PENDING" ? "PENDING" : "PAID",
      idVerified: true,
      specialRequests: b.notes,
    };
  });
}

export async function updatePartnerBookingStatus(id: string, status: string, reason?: string) {
  const { data } = await bookingClient.patch(`/api/v1/partner/bookings/${id}/status`, { status, reason });
  return data.data as {
    id: string;
    status: string;
    guestName?: string;
    guestEmail?: string;
  };
}

export async function getPartnerCalendar(from: string, to: string) {
  const { data } = await bookingClient.get("/api/v1/partner/calendar", { params: { from, to } });
  const payload = data as {
    data?: {
      id: string;
      vertical: string;
      title: string;
      status: string;
      allDay?: boolean;
      startDate?: string;
      endDate?: string;
      startAt?: string;
      endAt?: string;
      href?: string;
    }[];
  };
  return payload.data ?? [];
}

export async function listPendingPartners(page = 0) {
  const { data } = await bookingClient.get("/api/v1/admin/partners/pending", { params: { page } });
  return data as { data?: { content: PartnerProfile[] } };
}

export async function approvePartner(partnerId: string) {
  const { data } = await bookingClient.post(`/api/v1/admin/partners/${partnerId}/approve`);
  return data.data as PartnerProfile;
}

export async function rejectPartner(partnerId: string, reason?: string) {
  const { data } = await bookingClient.post(`/api/v1/admin/partners/${partnerId}/reject`, { reason });
  return data.data;
}

export async function getChatRooms() {
  const { data } = await bookingClient.get("/api/v1/messages/rooms");
  return data as { data?: { id: string; title: string; unreadCount: number }[] };
}

export async function getMessages(roomId: string) {
  const { data } = await bookingClient.get(`/api/v1/messages/rooms/${roomId}`);
  return data as { data?: { content: { id: string; content: string; senderId: string; createdAt: string }[] } };
}

export async function sendMessage(roomId: string, content: string) {
  const { data } = await bookingClient.post(`/api/v1/messages/rooms/${roomId}`, { content });
  return data;
}
