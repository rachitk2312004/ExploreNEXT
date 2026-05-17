import { createContext, useContext, useMemo, type ReactNode } from "react";
import { colors, spacing, radii, shadows, layout } from "./tokens";
import { typography } from "./typography";

export type AppTheme = {
  colors: typeof colors;
  spacing: typeof spacing;
  radii: typeof radii;
  shadows: typeof shadows;
  layout: typeof layout;
  typography: typeof typography;
};

const defaultTheme: AppTheme = {
  colors,
  spacing,
  radii,
  shadows,
  layout,
  typography,
};

const ThemeContext = createContext<AppTheme>(defaultTheme);

export function ThemeProvider({ children }: { children: ReactNode }) {
  const value = useMemo(() => defaultTheme, []);
  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
}

export function useTheme(): AppTheme {
  return useContext(ThemeContext);
}
