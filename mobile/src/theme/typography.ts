import { TextStyle } from "react-native";

export const typography = {
  displayXL: {
    fontFamily: "CormorantGaramond_700Bold",
    fontSize: 36,
    lineHeight: 42,
  },
  displayL: {
    fontFamily: "CormorantGaramond_700Bold",
    fontSize: 28,
    lineHeight: 34,
  },
  displayM: {
    fontFamily: "CormorantGaramond_600SemiBold",
    fontSize: 22,
    lineHeight: 28,
  },
  headingL: {
    fontFamily: "DMSans_600SemiBold",
    fontSize: 20,
    lineHeight: 26,
  },
  headingM: {
    fontFamily: "DMSans_600SemiBold",
    fontSize: 17,
    lineHeight: 22,
  },
  headingS: {
    fontFamily: "DMSans_600SemiBold",
    fontSize: 15,
    lineHeight: 20,
  },
  bodyL: {
    fontFamily: "DMSans_400Regular",
    fontSize: 16,
    lineHeight: 24,
  },
  bodyM: {
    fontFamily: "DMSans_400Regular",
    fontSize: 14,
    lineHeight: 21,
  },
  bodyS: {
    fontFamily: "DMSans_400Regular",
    fontSize: 12,
    lineHeight: 18,
  },
  labelM: {
    fontFamily: "DMSans_500Medium",
    fontSize: 13,
    lineHeight: 18,
  },
  labelS: {
    fontFamily: "DMSans_500Medium",
    fontSize: 11,
    lineHeight: 16,
    letterSpacing: 0.5,
  },
  monoM: {
    fontFamily: "JetBrainsMono_400Regular",
    fontSize: 14,
  },
  monoS: {
    fontFamily: "JetBrainsMono_400Regular",
    fontSize: 12,
  },
} as const satisfies Record<string, TextStyle>;

export type Typography = typeof typography;
