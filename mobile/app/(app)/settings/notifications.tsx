import { useCallback, useEffect, useState } from "react";
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  StyleSheet,
  Switch,
  Text,
  View,
} from "react-native";
import { router } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import {
  getNotificationPreferences,
  updateNotificationPreferences,
  type NotificationPreferences,
} from "../../../src/lib/api/notifications";
import {
  getPushPermissionState,
  registerForPushNotifications,
} from "../../../src/services/push-notifications";
import { colors, spacing, typography } from "../../../src/theme";

const ROWS: {
  key: keyof NotificationPreferences;
  label: string;
  description: string;
}[] = [
  {
    key: "bookingUpdates",
    label: "Booking updates",
    description: "Confirmations, changes, and payment status.",
  },
  {
    key: "tripReminders",
    label: "Trip reminders",
    description: "Upcoming trip and departure reminders.",
  },
  {
    key: "socialActivity",
    label: "Social activity",
    description: "Likes, comments, and follows.",
  },
  {
    key: "promotions",
    label: "Promotions",
    description: "Offers and marketing (off by default).",
  },
  {
    key: "pushEnabled",
    label: "Push notifications",
    description: "Device alerts. Off stops push only — inbox stays.",
  },
  {
    key: "emailProduct",
    label: "Product emails",
    description: "Optional product mail. Security emails stay on.",
  },
];

export default function NotificationPreferencesScreen() {
  const insets = useSafeAreaInsets();
  const [prefs, setPrefs] = useState<NotificationPreferences | null>(null);
  const [baseline, setBaseline] = useState<NotificationPreferences | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [permission, setPermission] = useState<"granted" | "denied" | "undetermined" | "unavailable">(
    "undetermined",
  );

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [res, perm] = await Promise.all([
        getNotificationPreferences(),
        getPushPermissionState(),
      ]);
      const data = (res?.data ?? res) as NotificationPreferences;
      setPrefs(data);
      setBaseline(data);
      setPermission(perm);
    } catch {
      setPrefs(null);
      setError("Could not load preferences. Check your connection and try again.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const save = async (next: NotificationPreferences) => {
    const previous = prefs;
    setPrefs(next);
    setSaving(true);
    setError(null);
    setMessage(null);
    try {
      if (next.pushEnabled && !previous?.pushEnabled) {
        const token = await registerForPushNotifications();
        const perm = await getPushPermissionState();
        setPermission(perm);
        if (!token && perm !== "granted") {
          // Keep preference on server, but surface OS denial clearly.
          setMessage("Push preference saved, but device permission is not granted.");
        }
      }
      const res = await updateNotificationPreferences(next);
      const saved = (res?.data ?? res) as NotificationPreferences;
      setPrefs(saved);
      setBaseline(saved);
      if (!message) setMessage("Preferences saved");
    } catch {
      setPrefs(previous);
      setError("Save failed. Your previous settings were restored.");
    } finally {
      setSaving(false);
    }
  };

  const toggle = (key: keyof NotificationPreferences, value: boolean) => {
    if (!prefs || saving) return;
    void save({ ...prefs, [key]: value });
  };

  return (
    <ScrollView
      style={styles.root}
      contentContainerStyle={{ paddingTop: insets.top + spacing.md, paddingBottom: insets.bottom + spacing.xl }}
    >
      <Pressable onPress={() => router.back()} style={styles.back}>
        <Text style={styles.backText}>← Back</Text>
      </Pressable>
      <Text style={styles.title}>Notification preferences</Text>
      <Text style={styles.sub}>
        Synced with your account. Security emails cannot be disabled.
      </Text>

      {loading ? (
        <ActivityIndicator style={{ marginTop: spacing.xl }} color={colors.accent} />
      ) : error && !prefs ? (
        <View style={styles.card}>
          <Text style={styles.error}>{error}</Text>
          <Pressable onPress={() => void load()} style={styles.retry}>
            <Text style={styles.retryText}>Retry</Text>
          </Pressable>
        </View>
      ) : prefs ? (
        <>
          <View style={styles.card}>
            {ROWS.map((row) => (
              <View key={String(row.key)} style={styles.row}>
                <View style={{ flex: 1, paddingRight: spacing.md }}>
                  <Text style={styles.rowLabel}>{row.label}</Text>
                  <Text style={styles.rowDesc}>{row.description}</Text>
                </View>
                <Switch
                  value={prefs[row.key]}
                  disabled={saving}
                  onValueChange={(v) => toggle(row.key, v)}
                  trackColor={{ false: colors.border, true: colors.accent }}
                />
              </View>
            ))}
          </View>

          {prefs.pushEnabled && permission === "denied" ? (
            <View style={[styles.card, styles.warn]}>
              <Text style={styles.warnText}>
                Push is enabled in your account, but this device denied notification permission. Enable
                notifications in system settings to receive alerts here.
              </Text>
            </View>
          ) : null}

          {prefs.pushEnabled && permission === "unavailable" ? (
            <View style={[styles.card, styles.warn]}>
              <Text style={styles.warnText}>
                Push registration is unavailable on this device (simulator or missing Expo token).
              </Text>
            </View>
          ) : null}

          <View style={styles.card}>
            <Text style={styles.rowLabel}>Always on</Text>
            <Text style={styles.rowDesc}>
              Password reset and verification emails are mandatory. In-app booking, payment, and system
              alerts still appear when push is off.
            </Text>
          </View>

          {message ? <Text style={styles.ok}>{message}</Text> : null}
          {error ? (
            <View>
              <Text style={styles.error}>{error}</Text>
              {baseline ? (
                <Pressable onPress={() => void save(prefs)} style={styles.retry}>
                  <Text style={styles.retryText}>Retry save</Text>
                </Pressable>
              ) : null}
            </View>
          ) : null}
          {saving ? <Text style={styles.muted}>Saving…</Text> : null}
        </>
      ) : null}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg, paddingHorizontal: spacing.lg },
  back: { marginBottom: spacing.sm },
  backText: { ...typography.labelM, color: colors.textSecondary },
  title: { ...typography.headingM, color: colors.textPrimary },
  sub: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs, marginBottom: spacing.lg },
  card: {
    backgroundColor: colors.surface,
    borderRadius: 16,
    paddingHorizontal: spacing.md,
    marginBottom: spacing.md,
  },
  row: {
    flexDirection: "row",
    alignItems: "center",
    paddingVertical: spacing.md,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.border,
  },
  rowLabel: { ...typography.labelM, color: colors.textPrimary },
  rowDesc: { ...typography.bodyS, color: colors.textSecondary, marginTop: 2 },
  error: { ...typography.bodyS, color: colors.danger, marginTop: spacing.sm },
  ok: { ...typography.bodyS, color: colors.success, marginTop: spacing.sm },
  muted: { ...typography.bodyS, color: colors.textMuted, marginTop: spacing.sm },
  retry: {
    marginTop: spacing.sm,
    alignSelf: "flex-start",
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: colors.border,
  },
  retryText: { ...typography.labelM, color: colors.textPrimary },
  warn: { backgroundColor: colors.warning + "22", padding: spacing.md },
  warnText: { ...typography.bodyS, color: colors.textPrimary },
});
