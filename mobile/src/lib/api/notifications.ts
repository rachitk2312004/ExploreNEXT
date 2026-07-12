import Constants from "expo-constants";
import { Platform } from "react-native";
import { createAuthenticatedClient } from "../api";

const NOTIFICATION_API =
  process.env.EXPO_PUBLIC_NOTIFICATION_API_URL ?? "http://localhost:8085";

const client = createAuthenticatedClient(NOTIFICATION_API);

export type AppNotification = {
  id: string;
  notificationType?: string;
  type?: string;
  category?: string;
  title: string;
  body: string;
  referenceId?: string;
  deepLink?: string;
  read: boolean;
  createdAt?: string;
};

export type NotificationPreferences = {
  bookingUpdates: boolean;
  tripReminders: boolean;
  socialActivity: boolean;
  promotions: boolean;
  pushEnabled: boolean;
  emailProduct: boolean;
};

export async function listNotifications(page = 0, size = 20) {
  const { data } = await client.get("/api/v1/notifications", { params: { page, size } });
  return data;
}

export async function notificationsUnreadCount() {
  const { data } = await client.get("/api/v1/notifications/unread-count");
  return data;
}

export async function markNotificationRead(id: string) {
  const { data } = await client.post(`/api/v1/notifications/${id}/read`, {});
  return data;
}

export async function markAllNotificationsRead() {
  const { data } = await client.post("/api/v1/notifications/read-all", {});
  return data;
}

export async function getNotificationPreferences() {
  const { data } = await client.get("/api/v1/notifications/preferences");
  return data;
}

export async function updateNotificationPreferences(prefs: NotificationPreferences) {
  const { data } = await client.put("/api/v1/notifications/preferences", prefs);
  return data;
}

export async function registerDevice(expoPushToken: string, deviceId: string) {
  const { data } = await client.post("/api/v1/devices/register", {
    platform: Platform.OS === "ios" ? "IOS" : Platform.OS === "android" ? "ANDROID" : "WEB",
    deviceId,
    expoPushToken,
    appVersion: Constants.expoConfig?.version ?? undefined,
    timezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
  });
  return data;
}

export async function unregisterDevice(deviceId: string) {
  try {
    await client.delete(`/api/v1/devices/${encodeURIComponent(deviceId)}`);
  } catch {
    /* best-effort */
  }
}
