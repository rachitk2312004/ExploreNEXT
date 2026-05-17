import { StyleSheet, Text, View } from "react-native";
import { getPasswordStrength } from "../../lib/password-strength";
import { colors, spacing, typography } from "../../theme";

type Props = { password: string };

export function PasswordStrength({ password }: Props) {
  const { level, label, color } = getPasswordStrength(password);
  if (!password) return null;

  return (
    <View style={styles.wrap}>
      <View style={styles.bar}>
        {[1, 2, 3, 4].map((i) => (
          <View
            key={i}
            style={[
              styles.segment,
              {
                backgroundColor: i <= level ? color : colors.border,
              },
            ]}
          />
        ))}
      </View>
      {label ? (
        <Text style={[typography.labelS, { color, marginTop: spacing.xs }]}>{label}</Text>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { marginTop: spacing.sm },
  bar: { flexDirection: "row", gap: spacing.xs },
  segment: { flex: 1, height: 4, borderRadius: 2 },
});
