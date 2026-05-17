import { useEffect, useState } from "react";
import { StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { searchPlaces, type PlaceCard } from "../../src/lib/api/places";
import { Card, ScreenHeader, StatusBadge } from "../../src/components/ui";
import { colors, spacing, typography } from "../../src/theme";

export default function MySubmissionsScreen() {
  const [items, setItems] = useState<PlaceCard[]>([]);

  useEffect(() => {
    searchPlaces({ size: 50 }).then((r) => setItems(r.content ?? []));
  }, []);

  return (
    <View style={styles.root}>
      <ScreenHeader title="My Submissions" />
      <FlashList
        data={items}
        contentContainerStyle={{ padding: spacing.lg }}
        keyExtractor={(p) => p.id}
        ListEmptyComponent={
          <Text style={styles.empty}>No submissions yet</Text>
        }
        renderItem={({ item }) => (
          <Card style={{ marginBottom: spacing.md }}>
            <Text style={typography.headingS}>{item.name}</Text>
            <Text style={styles.meta}>{item.city}</Text>
            <StatusBadge status="pending" label="Under review" />
          </Card>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  meta: { ...typography.bodyS, color: colors.textSecondary, marginVertical: spacing.xs },
  empty: { ...typography.bodyM, color: colors.textMuted, textAlign: "center", marginTop: spacing.xxxl },
});
