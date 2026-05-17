import { useState } from "react";
import { Pressable } from "react-native";
import { Ionicons } from "@expo/vector-icons";
import { Input } from "../ui/Input";
import { useTheme } from "../../theme";

type Props = Omit<React.ComponentProps<typeof Input>, "secureTextEntry" | "rightSlot">;

export function PasswordInput(props: Props) {
  const { colors } = useTheme();
  const [visible, setVisible] = useState(false);

  return (
    <Input
      {...props}
      secureTextEntry={!visible}
      rightSlot={
        <Pressable onPress={() => setVisible((v) => !v)} hitSlop={8}>
          <Ionicons
            name={visible ? "eye-off-outline" : "eye-outline"}
            size={20}
            color={colors.textMuted}
          />
        </Pressable>
      }
    />
  );
}
