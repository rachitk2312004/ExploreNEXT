import { useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { BlurView } from "expo-blur";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import Animated, { FadeIn } from "react-native-reanimated";
import { useAuth } from "../../src/store/auth";
import { clearTokens } from "../../src/lib/api";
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

  const isPremium =
    user?.subscriptionType === "PREMIUM" ||
    user?.roles?.some((r) => r === "PREMIUM" || r === "SUBSCRIBED_USER");

  const logout = async () => {
    await clearTokens();
    setUser(null);
    router.replace("/");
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
          <Text style={styles.empty}>Your planned trips will appear here.</Text>
        )}
        {tab === "saved" && (
          <Text style={styles.empty}>Saved places coming soon.</Text>
        )}
        {tab === "reviews" && (
          <Text style={styles.empty}>Your reviews will appear here.</Text>
        )}
        {tab === "settings" && (
          <>
            <RoleModeSwitcher />
            <SettingsSections
            onLogout={logout}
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

function SettingsSections({
  onLogout,
  isPartner,
  isAdmin,
}: {
  onLogout: () => void;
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
        { icon: "lock-closed-outline", label: "Change Password" },
        { icon: "notifications-outline", label: "Notifications" },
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
        { icon: "card-outline", label: "Manage Plan" },
        { icon: "receipt-outline", label: "Billing History" },
      ],
    },
    {
      title: "Danger Zone",
      rows: [{ icon: "trash-outline", label: "Delete Account", danger: true }],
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
