import axios from "axios";
import type { ApiResponse } from "@/lib/types";
import { attachForbiddenHandler } from "@/lib/api/axios-auth";
import { attachAuthInterceptors } from "@/lib/api/attach-auth";

const NOTIFICATION_API =
  process.env.NEXT_PUBLIC_NOTIFICATION_API_URL ?? "http://localhost:8085";

export const notificationApi = axios.create({ baseURL: NOTIFICATION_API });
attachForbiddenHandler(notificationApi);
attachAuthInterceptors(notificationApi);

export type NotificationType = string;

export interface AppNotification {
  id: string;
  notificationType: NotificationType;
  type?: NotificationType;
  category?: string;
  title: string;
  body: string;
  referenceId?: string;
  deepLink?: string;
  read: boolean;
  createdAt?: string;
}

export interface NotificationPage {
  content: AppNotification[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last?: boolean;
}

export interface NotificationPreferences {
  bookingUpdates: boolean;
  tripReminders: boolean;
  socialActivity: boolean;
  promotions: boolean;
  pushEnabled: boolean;
  emailProduct: boolean;
}

export async function listNotifications(page = 0, size = 20) {
  const { data } = await notificationApi.get<ApiResponse<NotificationPage>>("/api/v1/notifications", {
    params: { page, size },
  });
  return data;
}

export async function notificationsUnreadCount() {
  const { data } = await notificationApi.get<ApiResponse<{ count: number }>>(
    "/api/v1/notifications/unread-count"
  );
  return data;
}

export async function markNotificationRead(id: string) {
  const { data } = await notificationApi.post<ApiResponse<null>>(`/api/v1/notifications/${id}/read`, {});
  return data;
}

export async function markAllNotificationsRead() {
  const { data } = await notificationApi.post<ApiResponse<{ updated: number }>>(
    "/api/v1/notifications/read-all",
    {}
  );
  return data;
}

export async function getNotificationPreferences() {
  const { data } = await notificationApi.get<ApiResponse<NotificationPreferences>>(
    "/api/v1/notifications/preferences"
  );
  return data;
}

export async function updateNotificationPreferences(prefs: NotificationPreferences) {
  const { data } = await notificationApi.put<ApiResponse<NotificationPreferences>>(
    "/api/v1/notifications/preferences",
    prefs
  );
  return data;
}
