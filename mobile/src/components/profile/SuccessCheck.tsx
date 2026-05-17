import { StyleSheet, View } from "react-native";
import { Ionicons } from "@expo/vector-icons";
import Animated, { FadeIn, ZoomIn } from "react-native-reanimated";
import { colors } from "../../theme";

export function SuccessCheck() {
  return (
    <Animated.View entering={ZoomIn.springify()} style={styles.wrap}>
      <Animated.View entering={FadeIn.delay(100)} style={styles.circle}>
        <Ionicons name="checkmark" size={48} color={colors.textInverse} />
      </Animated.View>
    </Animated.View>
  );
}

const styles = StyleSheet.create({
  wrap: { alignItems: "center", justifyContent: "center" },
  circle: {
    width: 96,
    height: 96,
    borderRadius: 48,
    backgroundColor: colors.success,
    alignItems: "center",
    justifyContent: "center",
  },
});
