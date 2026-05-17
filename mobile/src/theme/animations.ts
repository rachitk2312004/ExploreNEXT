import { FadeIn, FadeInDown, SlideInDown } from "react-native-reanimated";

export const screenEnter = FadeIn.duration(300);

export const screenEnterSlide = SlideInDown.duration(300).springify().damping(18);

export const listItemEnter = (index: number) =>
  FadeInDown.delay(index * 80).duration(300);

export const tabContentEnter = FadeIn.duration(200);
