import * as Notifications from "expo-notifications";
import * as Device from "expo-device";
import { Platform } from "react-native";
import * as SecureStore from "expo-secure-store";
import type { PermissionResponse } from "expo-modules-core";
import { registerDevice } from "../lib/api/notifications";

const DEVICE_ID_KEY = "explorenext.deviceId";

Notifications.setNotificationHandler({
  handleNotification: async () => ({
    shouldShowAlert: true,
    shouldPlaySound: true,
    shouldSetBadge: true,
    shouldShowBanner: true,
    shouldShowList: true,
  }),
});

export async function getOrCreateDeviceId(): Promise<string> {
  const existing = await SecureStore.getItemAsync(DEVICE_ID_KEY);
  if (existing) return existing;
  const id = `expo-${Platform.OS}-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
  await SecureStore.setItemAsync(DEVICE_ID_KEY, id);
  return id;
}

export type PushPermissionState = "granted" | "denied" | "undetermined" | "unavailable";

/** OS permission only — does not claim push is deliverable without a registered token. */
export async function getPushPermissionState(): Promise<PushPermissionState> {
  if (!Device.isDevice) return "unavailable";
  try {
    const existing = (await Notifications.getPermissionsAsync()) as PermissionResponse;
    if (existing.granted) return "granted";
    if (existing.status === "denied" || existing.canAskAgain === false) return "denied";
    return "undetermined";
  } catch {
    return "unavailable";
  }
}

/** Request permission, obtain Expo token, and register with notification-service when authenticated. */
export async function registerForPushNotifications(): Promise<string | null> {
  if (!Device.isDevice) return null;

  const existing = (await Notifications.getPermissionsAsync()) as PermissionResponse;
  let granted = existing.granted;
  if (!granted) {
    const req = (await Notifications.requestPermissionsAsync()) as PermissionResponse;
    granted = req.granted;
  }
  if (!granted) return null;

  if (Platform.OS === "android") {
    await Notifications.setNotificationChannelAsync("default", {
      name: "ExploreNEXT",
      importance: Notifications.AndroidImportance.MAX,
    });
  }

  try {
    const token = await Notifications.getExpoPushTokenAsync();
    const expoPushToken = token.data;
    const deviceId = await getOrCreateDeviceId();
    try {
      await registerDevice(expoPushToken, deviceId);
    } catch {
      // Token still usable locally; registration may fail if logged out or service down.
    }
    return expoPushToken;
  } catch {
    return null;
  }
}

export async function getStoredDeviceId(): Promise<string | null> {
  return SecureStore.getItemAsync(DEVICE_ID_KEY);
}
