import { useState } from "react";
import { Alert, Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { BlurView } from "expo-blur";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import Animated, { FadeIn } from "react-native-reanimated";
import { useAuth } from "../../src/store/auth";
import { usePlacesStore } from "../../src/store/places";
import { logoutAllDevices, logoutCurrentSession } from "../../src/lib/api";
import { isPremiumUser } from "../../src/lib/premium";
import { RoleModeSwitcher } from "../../src/components/auth/RoleModeSwitcher";
import { AnimatedPressable } from "../../src/components/ui/AnimatedPressable";
import { Card, StatusBadge } from "../../src/components/ui";
import { PROFILE_HEADER } from "../../src/constants/images";
import { isAdminRole, isPartnerRole } from "../../src/constants/partner";
import { colors, radii, spacing, typography } from "../../src/theme";

type ProfileTab = "trips" | "saved" | "reviews" | "settings";

const TABS: { id: ProfileTab; label: string }[] = [
  { id: "trips", label: "My Trips" },
  { id: "saved", label: "Saved" },
  { id: "reviews", label: "Reviews" },
  { id: "settings", label: "Settings" },
];

export default function ProfileScreen() {
  const insets = useSafeAreaInsets();
  const user = useAuth((s) => s.user);
  const setUser = useAuth((s) => s.setUser);
  const [tab, setTab] = useState<ProfileTab>("settings");

  const isPremium = isPremiumUser(user);

  const logout = async () => {
    const { getStoredDeviceId } = await import("../../src/services/push-notifications");
    const { unregisterDevice } = await import("../../src/lib/api/notifications");
    const deviceId = await getStoredDeviceId();
    if (deviceId) await unregisterDevice(deviceId);
    await logoutCurrentSession();
    setUser(null);
    router.replace("/");
  };

  const logoutEverywhere = () => {
    Alert.alert("Log out everywhere?", "This revokes sessions on all devices.", [
      { text: "Cancel", style: "cancel" },
      {
        text: "Log out all",
        style: "destructive",
        onPress: () => {
          void (async () => {
            await logoutAllDevices();
            setUser(null);
            router.replace("/");
          })();
        },
      },
    ]);
  };

  const stats = [
    { label: "Trips Planned", value: "0" },
    { label: "Places Visited", value: "0" },
    { label: "Reviews Written", value: "0" },
  ];

  return (
    <ScrollView
      style={styles.root}
      contentContainerStyle={{ paddingBottom: insets.bottom + spacing.giant }}
      showsVerticalScrollIndicator={false}
    >
      <View style={styles.header}>
        <Image source={{ uri: PROFILE_HEADER }} style={styles.headerImg} contentFit="cover" />
        <BlurView intensity={40} tint="dark" style={StyleSheet.absoluteFill} />
        <View style={[styles.avatarWrap, { top: 120 + insets.top }]}>
          <View style={[styles.avatar, styles.avatarPlaceholder]}>
            <Ionicons name="person" size={36} color={colors.textMuted} />
          </View>
          <View style={styles.avatarEdit}>
            <Ionicons name="camera" size={16} color={colors.textInverse} />
          </View>
        </View>
      </View>

      <View style={[styles.info, { marginTop: 56 + insets.top }]}>
        <Text style={styles.name}>{user?.fullName ?? "Traveler"}</Text>
        <Text style={styles.email}>{user?.email}</Text>
        {isPremium ? (
          <StatusBadge status="premium" label="Premium Member" />
        ) : (
          <View style={styles.freeBadge}>
            <Text style={styles.freeText}>Free Plan</Text>
          </View>
        )}
      </View>

      <Card style={styles.statsCard} padded={false}>
        <View style={styles.statsRow}>
          {stats.map((s, i) => (
            <View key={s.label} style={[styles.statCol, i > 0 && styles.statBorder]}>
              <Text style={styles.statValue}>{s.value}</Text>
              <Text style={styles.statLabel}>{s.label}</Text>
            </View>
          ))}
        </View>
      </Card>

      <View style={styles.tabBar}>
        {TABS.map((t) => {
          const active = tab === t.id;
          return (
            <Pressable key={t.id} onPress={() => setTab(t.id)} style={styles.tab}>
              <Text style={[styles.tabLabel, active && styles.tabLabelActive]}>{t.label}</Text>
              {active ? <View style={styles.tabUnderline} /> : null}
            </Pressable>
          );
        })}
      </View>

      <Animated.View entering={FadeIn.duration(200)} style={styles.tabBody}>
        {tab === "trips" && (
          <AnimatedPressable onPress={() => router.push("/(app)/trips" as never)} style={styles.linkCard}>
            <Text style={typography.bodyM}>Open My Trips</Text>
            <Text style={[typography.labelS, { color: colors.textMuted, marginTop: 4 }]}>
              View and manage planned trips
            </Text>
          </AnimatedPressable>
        )}
        {tab === "saved" && <SavedPlacesTab />}
        {tab === "reviews" && (
          <Text style={styles.empty}>Your reviews will appear here when a reviews history API is available.</Text>
        )}
        {tab === "settings" && (
          <>
            <RoleModeSwitcher />
            <SettingsSections
            onLogout={logout}
            onLogoutAll={logoutEverywhere}
            isPartner={isPartnerRole(user?.roles)}
            isAdmin={isAdminRole(user?.roles)}
          />
          </>
        )}
      </Animated.View>

      {!user?.profileCompleted ? (
        <AnimatedPressable
          onPress={() => router.push("/profile/onboarding" as never)}
          style={styles.completeBanner}
        >
          <Text style={[typography.labelM, { color: colors.textInverse }]}>
            Complete your profile →
          </Text>
        </AnimatedPressable>
      ) : null}
    </ScrollView>
  );
}

function SavedPlacesTab() {
  const savedSlugs = usePlacesStore((s) => s.savedSlugs);
  if (savedSlugs.length === 0) {
    return <Text style={styles.empty}>No saved places yet. Bookmark places from their detail screen.</Text>;
  }
  return (
    <View style={{ gap: spacing.sm }}>
      {savedSlugs.map((slug) => (
        <AnimatedPressable
          key={slug}
          onPress={() => router.push(`/places/${slug}` as never)}
          style={styles.linkCard}
        >
          <Text style={typography.bodyM}>{slug}</Text>
        </AnimatedPressable>
      ))}
    </View>
  );
}

function SettingsSections({
  onLogout,
  onLogoutAll,
  isPartner,
  isAdmin,
}: {
  onLogout: () => void;
  onLogoutAll: () => void;
  isPartner?: boolean;
  isAdmin?: boolean;
}) {
  const sections: {
    title: string;
    rows: { icon: keyof typeof Ionicons.glyphMap; label: string; danger?: boolean; onPress?: () => void }[];
  }[] = [
    {
      title: "Account",
      rows: [
        { icon: "person-outline", label: "Edit Profile", onPress: () => router.push("/profile/onboarding" as never) },
        { icon: "bed-outline", label: "My Bookings", onPress: () => router.push("/bookings/history" as never) },
        { icon: "calendar-outline", label: "Booking History", onPress: () => router.push("/bookings/my" as never) },
        { icon: "wallet-outline", label: "Payments & Invoices", onPress: () => router.push("/profile/finance" as never) },
        { icon: "sparkles-outline", label: "AI Planner", onPress: () => router.push("/planner" as never) },
        { icon: "lock-closed-outline", label: "Change Password", onPress: () => router.push("/forgot-password" as never) },
        { icon: "notifications-outline", label: "Notifications", onPress: () => router.push("/(app)/notifications" as never) },
        { icon: "options-outline", label: "Notification preferences", onPress: () => router.push("/(app)/settings/notifications" as never) },
      ],
    },
    ...(isAdmin
      ? [
          {
            title: "Administration",
            rows: [
              {
                icon: "shield-checkmark-outline" as const,
                label: "Admin Panel",
                onPress: () => router.push("/admin" as never),
              },
            ],
          },
        ]
      : []),
    ...(isPartner
      ? [
          {
            title: "Partner",
            rows: [
              {
                icon: "business-outline" as const,
                label: "Partner Dashboard",
                onPress: () => router.push("/partner" as never),
              },
              {
                icon: "add-circle-outline" as const,
                label: "Partner Onboarding",
                onPress: () => router.push("/partner/onboard" as never),
              },
            ],
          },
        ]
      : [
          {
            title: "Partner",
            rows: [
              {
                icon: "storefront-outline" as const,
                label: "Become a Partner",
                onPress: () => router.push("/partner/onboard" as never),
              },
            ],
          },
        ]),
    {
      title: "Subscription",
      rows: [
        {
          icon: "card-outline",
          label: "Manage Plan",
          onPress: () => router.push("/subscription" as never),
        },
        {
          icon: "sparkles-outline",
          label: "Upgrade to Premium",
          onPress: () => router.push("/subscription" as never),
        },
      ],
    },
    {
      title: "Danger Zone",
      rows: [
        {
          icon: "phone-portrait-outline",
          label: "Log out all devices",
          danger: true,
          onPress: onLogoutAll,
        },
        { icon: "trash-outline", label: "Delete Account", danger: true, onPress: () => Alert.alert("Unavailable", "Account self-deletion is not available yet. Contact support if you need your account closed.") },
      ],
    },
  ];

  return (
    <View style={{ gap: spacing.md }}>
      {sections.map((section) => (
        <Card key={section.title} padded={false}>
          <Text style={styles.sectionTitle}>{section.title}</Text>
          {section.rows.map((row, i) => (
            <Pressable
              key={row.label}
              onPress={row.onPress}
              style={[styles.settingRow, i > 0 && styles.settingBorder]}
            >
              <Ionicons name={row.icon} size={22} color={row.danger ? colors.danger : colors.primary} />
              <Text style={[styles.settingLabel, row.danger && { color: colors.danger }]}>{row.label}</Text>
              <Ionicons name="chevron-forward" size={20} color={colors.textMuted} />
            </Pressable>
          ))}
        </Card>
      ))}
      <Pressable onPress={onLogout} style={{ padding: spacing.lg }}>
        <Text style={[typography.labelM, { color: colors.textSecondary, textAlign: "center" }]}>Log out</Text>
      </Pressable>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  header: { height: 180, overflow: "visible" },
  headerImg: { ...StyleSheet.absoluteFillObject },
  avatarWrap: {
    position: "absolute",
    alignSelf: "center",
    width: 80,
    height: 80,
  },
  avatar: {
    width: 80,
    height: 80,
    borderRadius: 40,
    borderWidth: 3,
    borderColor: colors.surface,
    backgroundColor: colors.surfaceAlt,
  },
  avatarPlaceholder: { alignItems: "center", justifyContent: "center" },
  avatarEdit: {
    position: "absolute",
    bottom: 0,
    right: 0,
    width: 28,
    height: 28,
    borderRadius: 14,
    backgroundColor: colors.accent,
    alignItems: "center",
    justifyContent: "center",
    borderWidth: 2,
    borderColor: colors.surface,
  },
  info: { alignItems: "center", paddingHorizontal: spacing.lg },
  name: { ...typography.displayM, color: colors.textPrimary },
  email: { ...typography.bodyM, color: colors.textSecondary, marginTop: spacing.xs },
  freeBadge: {
    marginTop: spacing.md,
    backgroundColor: colors.surfaceAlt,
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.xs,
    borderRadius: radii.pill,
  },
  freeText: { ...typography.labelS, color: colors.textSecondary, textTransform: "uppercase" },
  statsCard: { marginHorizontal: spacing.lg, marginTop: spacing.xl },
  statsRow: { flexDirection: "row" },
  statCol: { flex: 1, alignItems: "center", paddingVertical: spacing.lg },
  statBorder: { borderLeftWidth: StyleSheet.hairlineWidth, borderLeftColor: colors.border },
  statValue: { ...typography.headingL, color: colors.accent },
  statLabel: { ...typography.labelS, color: colors.textSecondary, textAlign: "center", marginTop: spacing.xs },
  tabBar: {
    flexDirection: "row",
    marginTop: spacing.xl,
    paddingHorizontal: spacing.lg,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.border,
  },
  tab: { flex: 1, alignItems: "center", paddingVertical: spacing.md },
  tabLabel: { ...typography.labelM, color: colors.textMuted },
  tabLabelActive: { color: colors.primary },
  tabUnderline: {
    position: "absolute",
    bottom: 0,
    height: 2,
    width: "80%",
    backgroundColor: colors.accent,
    borderRadius: 1,
  },
  tabBody: { padding: spacing.lg },
  empty: { ...typography.bodyM, color: colors.textSecondary, textAlign: "center", marginTop: spacing.xl },
  linkCard: {
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    padding: spacing.lg,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: colors.border,
  },
  sectionTitle: {
    ...typography.labelS,
    color: colors.textMuted,
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.md,
    textTransform: "uppercase",
  },
  settingRow: {
    flexDirection: "row",
    alignItems: "center",
    paddingVertical: spacing.lg,
    paddingHorizontal: spacing.lg,
    gap: spacing.md,
  },
  settingBorder: { borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: colors.border },
  settingLabel: { ...typography.bodyM, color: colors.textPrimary, flex: 1 },
  completeBanner: {
    margin: spacing.lg,
    backgroundColor: colors.primary,
    padding: spacing.lg,
    borderRadius: radii.lg,
    alignItems: "center",
  },
});
