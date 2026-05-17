import { StyleSheet, Text, View } from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import LottieView from "lottie-react-native";
import { Button } from "../../src/components/ui";
import { formatInr } from "../../src/lib/trips/format";
import { colors, spacing, typography } from "../../src/theme";

export default function BookingSuccessScreen() {
  const insets = useSafeAreaInsets();
  const { bookingId, amount, title, tripId } = useLocalSearchParams<{
    bookingId?: string;
    amount?: string;
    title?: string;
    tripId?: string;
  }>();

  const displayTitle = title ? decodeURIComponent(title) : "Your stay";

  return (
    <View style={[styles.root, { paddingTop: insets.top + spacing.xxxl, paddingBottom: insets.bottom + spacing.xl }]}>
      <LottieView
        autoPlay
        loop={false}
        style={styles.lottie}
        source={{
          uri: "https://assets10.lottiefiles.com/packages/lf20_jbrwo3ie.json",
        }}
      />
      <Text style={styles.title}>Booking Confirmed! 🎉</Text>
      <Text style={[typography.bodyM, { color: "rgba(255,255,255,0.85)", textAlign: "center", marginTop: spacing.md }]}>
        {displayTitle}
      </Text>
      <Text style={[typography.monoM, { color: colors.accent, marginTop: spacing.lg }]}>
        ID #{bookingId?.slice(0, 12) ?? "—"}
      </Text>
      <Text style={[typography.headingM, { color: colors.textInverse, marginTop: spacing.sm }]}>
        {formatInr(Number(amount) || 0)}
      </Text>
      <View style={{ width: "100%", marginTop: spacing.xxxl, gap: spacing.md }}>
        <Button label="Download Confirmation" variant="secondary" onPress={() => {}} />
        <Button
          label="Back to Itinerary"
          onPress={() =>
            tripId ? router.replace(`/trips/${tripId}` as never) : router.replace("/(app)/trips" as never)
          }
        />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  root: {
    flex: 1,
    backgroundColor: colors.primary,
    alignItems: "center",
    paddingHorizontal: spacing.xxl,
  },
  lottie: { width: 160, height: 160 },
  title: {
    ...typography.displayL,
    color: colors.textInverse,
    fontFamily: "CormorantGaramond_600SemiBold",
    textAlign: "center",
    marginTop: spacing.lg,
  },
});
