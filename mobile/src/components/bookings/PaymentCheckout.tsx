import { useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { Input } from "../ui/Input";
import { Button } from "../ui/Button";
import { formatInr } from "../../lib/trips/format";
import { colors, radii, spacing, typography } from "../../theme";

type Method = "UPI" | "CARD" | "NETBANKING" | "WALLET";

type Props = {
  amount: number;
  breakdown: { label: string; amount: number }[];
  onPay: (method: Method) => void;
  loading?: boolean;
};

export function PaymentCheckout({ amount, breakdown, onPay, loading }: Props) {
  const [method, setMethod] = useState<Method>("UPI");
  const taxes = breakdown.find((b) => b.label.includes("Tax"))?.amount ?? amount * 0.12;

  return (
    <View>
      <View style={styles.breakdown}>
        {breakdown.map((row) => (
          <View key={row.label} style={styles.breakRow}>
            <Text style={typography.bodyM}>{row.label}</Text>
            <Text style={typography.monoM}>{formatInr(row.amount)}</Text>
          </View>
        ))}
        <View style={styles.divider} />
        <View style={styles.breakRow}>
          <Text style={typography.headingM}>Total</Text>
          <Text style={[typography.headingL, { color: colors.accent }]}>{formatInr(amount)}</Text>
        </View>
        <Text style={[typography.labelS, { color: colors.textMuted, marginTop: spacing.xs }]}>
          Includes taxes {formatInr(taxes)}
        </Text>
      </View>

      <Text style={[typography.headingS, { marginTop: spacing.xl }]}>Payment method</Text>
      <View style={styles.tabs}>
        {(["UPI", "CARD", "NETBANKING", "WALLET"] as Method[]).map((m) => (
          <Pressable key={m} onPress={() => setMethod(m)} style={[styles.tab, method === m && styles.tabOn]}>
            <Text style={[typography.labelS, { color: method === m ? colors.textInverse : colors.textSecondary }]}>
              {m === "NETBANKING" ? "Net Banking" : m}
            </Text>
          </Pressable>
        ))}
      </View>

      {method === "UPI" ? (
        <Input label="UPI ID" placeholder="name@upi" autoCapitalize="none" style={{ marginTop: spacing.md }} />
      ) : null}
      {method === "CARD" ? (
        <>
          <Input label="Card number" placeholder="4242 4242 4242 4242" keyboardType="number-pad" style={{ marginTop: spacing.md }} />
          <View style={{ flexDirection: "row", gap: spacing.md }}>
            <Input label="Expiry" placeholder="MM/YY" style={{ flex: 1, marginTop: spacing.sm }} />
            <Input label="CVV" placeholder="***" secureTextEntry style={{ flex: 1, marginTop: spacing.sm }} />
          </View>
        </>
      ) : null}

      <Button
        label={`Pay ${formatInr(amount)} Securely 🔒`}
        onPress={() => onPay(method)}
        loading={loading}
        style={{ marginTop: spacing.xxl, height: 60 }}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  breakdown: {
    marginTop: spacing.lg,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    borderWidth: 1,
    borderColor: colors.border,
  },
  breakRow: { flexDirection: "row", justifyContent: "space-between", marginTop: spacing.sm },
  divider: { height: 1, backgroundColor: colors.border, marginVertical: spacing.md },
  tabs: { flexDirection: "row", flexWrap: "wrap", gap: spacing.sm, marginTop: spacing.md },
  tab: {
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    borderRadius: radii.pill,
    borderWidth: 1,
    borderColor: colors.border,
    backgroundColor: colors.surface,
  },
  tabOn: { backgroundColor: colors.primary, borderColor: colors.primary },
});
