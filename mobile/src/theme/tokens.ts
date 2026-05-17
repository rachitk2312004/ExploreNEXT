export const colors = {
  primary: "#1A3C5E",
  accent: "#F4845F",
  accentLight: "#FEF0EB",
  success: "#2ECC71",
  warning: "#F39C12",
  danger: "#E74C3C",
  bg: "#F8F6F1",
  surface: "#FFFFFF",
  surfaceAlt: "#F0EDE8",
  textPrimary: "#1C1C1E",
  textSecondary: "#6B7280",
  textMuted: "#9CA3AF",
  textInverse: "#FFFFFF",
  border: "#E5E0D8",
  borderStrong: "#C9C3BB",
  overlay: "rgba(26, 60, 94, 0.6)",
} as const;

export const spacing = {
  xs: 4,
  sm: 8,
  md: 12,
  lg: 16,
  xl: 20,
  xxl: 24,
  xxxl: 32,
  huge: 48,
  giant: 64,
} as const;

export const radii = {
  xs: 4,
  sm: 8,
  md: 12,
  lg: 16,
  xl: 20,
  xxl: 24,
  pill: 999,
} as const;

export const shadows = {
  cardShadow: {
    shadowColor: "#1A3C5E",
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.08,
    shadowRadius: 8,
    elevation: 3,
  },
  modalShadow: {
    shadowColor: "#000",
    shadowOffset: { width: 0, height: -4 },
    shadowOpacity: 0.12,
    shadowRadius: 16,
    elevation: 8,
  },
} as const;

export const layout = {
  buttonHeight: 52,
  inputHeight: 56,
  tabIconSize: 24,
} as const;

export type Colors = typeof colors;
export type Spacing = typeof spacing;
export type Radii = typeof radii;
