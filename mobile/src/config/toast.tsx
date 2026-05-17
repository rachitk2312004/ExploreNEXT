import { BaseToast, ErrorToast, type ToastConfig } from "react-native-toast-message";
import { colors } from "../theme/tokens";
import { typography } from "../theme/typography";
import { radii, spacing } from "../theme/tokens";

export const toastConfig: ToastConfig = {
  success: (props) => (
    <BaseToast
      {...props}
      style={{
        borderLeftColor: colors.success,
        backgroundColor: colors.surface,
        borderRadius: radii.md,
        paddingVertical: spacing.sm,
      }}
      contentContainerStyle={{ paddingHorizontal: spacing.lg }}
      text1Style={{ ...typography.headingS, color: colors.textPrimary }}
      text2Style={{ ...typography.bodyS, color: colors.textSecondary }}
      text2NumberOfLines={3}
    />
  ),
  error: (props) => (
    <ErrorToast
      {...props}
      style={{
        borderLeftColor: colors.danger,
        backgroundColor: colors.surface,
        borderRadius: radii.md,
      }}
      contentContainerStyle={{ paddingHorizontal: spacing.lg }}
      text1Style={{ ...typography.headingS, color: colors.textPrimary }}
      text2Style={{ ...typography.bodyS, color: colors.textSecondary }}
      text2NumberOfLines={3}
    />
  ),
  info: (props) => (
    <BaseToast
      {...props}
      style={{
        borderLeftColor: colors.primary,
        backgroundColor: colors.surface,
        borderRadius: radii.md,
      }}
      contentContainerStyle={{ paddingHorizontal: spacing.lg }}
      text1Style={{ ...typography.headingS, color: colors.textPrimary }}
      text2Style={{ ...typography.bodyS, color: colors.textSecondary }}
    />
  ),
};
