import { useCallback, useState } from "react";
import { ActivityIndicator, StyleSheet, View } from "react-native";
import { useFocusEffect, useLocalSearchParams } from "expo-router";
import { ItineraryView } from "../../../src/components/trips/ItineraryView";
import { getBudget, getTrip, refreshWeather, type BudgetAnalysis, type TripDetail } from "../../../src/lib/api/trips";
import { colors } from "../../../src/theme";

export default function ItineraryScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const [trip, setTrip] = useState<TripDetail | null>(null);
  const [budget, setBudget] = useState<BudgetAnalysis | undefined>();
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    if (!id) return;
    setLoading(true);
    try {
      const [detail, budgetData] = await Promise.all([
        getTrip(id),
        getBudget(id).catch(() => undefined),
      ]);
      let t = detail;
      if (!t.weather?.length) {
        try {
          const w = await refreshWeather(id);
          t = { ...t, weather: w };
        } catch {
          /* optional */
        }
      }
      setTrip(t);
      setBudget(budgetData ?? t.budget);
    } finally {
      setLoading(false);
    }
  }, [id]);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load])
  );

  if (loading || !trip) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={colors.accent} />
      </View>
    );
  }

  return <ItineraryView trip={trip} budget={budget} onRefresh={load} />;
}

const styles = StyleSheet.create({
  center: { flex: 1, alignItems: "center", justifyContent: "center", backgroundColor: colors.bg },
});
