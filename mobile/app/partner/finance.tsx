import { StyleSheet, View } from "react-native";
import { router } from "expo-router";
import { PartnerFinancePanel } from "../../src/components/partner/PartnerFinancePanel";
import { ScreenHeader } from "../../src/components/ui";
import { colors } from "../../src/theme";

export default function PartnerFinanceScreen() {
  return (
    <View style={styles.root}>
      <ScreenHeader title="Partner Finance" onBack={() => router.back()} />
      <PartnerFinancePanel />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
});
