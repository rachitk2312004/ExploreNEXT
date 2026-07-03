import { useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { router } from "expo-router";
import { validateCoupon } from "../../lib/api/finance";
import { Input } from "../ui";
import { colors, radii, spacing, typography } from "../../theme";

export function HomeCouponsBanner() {
  const [code, setCode] = useState("");
  const [message, setMessage] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const onValidate = async () => {
    const trimmed = code.trim();
    if (!trimmed) return;
    setLoading(true);
    setMessage(null);
    try {
      const res = await validateCoupon(trimmed, 5000);
      const discount = res.data?.discountAmount ?? res.data?.discount;
      setMessage(
        discount != null
          ? `Valid! Save ₹${Number(discount).toLocaleString("en-IN")} on your next booking.`
          : "Coupon is valid for your next booking."
      );
    } catch {
      setMessage("Invalid or expired coupon code.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={styles.wrap} accessibilityLabel="Coupon code entry">
      <View style={styles.header}>
        <Text style={styles.title}>Have a coupon?</Text>
        <Pressable accessibilityRole="link" onPress={() => router.push("/profile/finance" as never)}>
          <Text style={styles.link}>Payment history</Text>
        </Pressable>
      </View>
      <View style={styles.row}>
        <View style={{ flex: 1 }}>
          <Input value={code} onChangeText={setCode} placeholder="Enter code" autoCapitalize="characters" />
        </View>
        <Pressable
          accessibilityRole="button"
          accessibilityLabel="Apply coupon"
          onPress={() => void onValidate()}
          disabled={loading}
          style={[styles.apply, loading && { opacity: 0.6 }]}
        >
          <Text style={styles.applyText}>{loading ? "…" : "Apply"}</Text>
        </Pressable>
      </View>
      {message ? <Text style={styles.message}>{message}</Text> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: {
    marginHorizontal: spacing.lg,
    marginTop: spacing.md,
    padding: spacing.lg,
    borderRadius: radii.lg,
    backgroundColor: colors.accentLight,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: colors.accent,
  },
  header: { flexDirection: "row", justifyContent: "space-between", alignItems: "center" },
  title: { ...typography.headingS, color: colors.textPrimary },
  link: { ...typography.labelS, color: colors.accent },
  row: { flexDirection: "row", gap: spacing.sm, marginTop: spacing.md, alignItems: "center" },
  apply: {
    backgroundColor: colors.accent,
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
    borderRadius: radii.md,
  },
  applyText: { ...typography.labelM, color: colors.textInverse },
  message: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.sm },
});
