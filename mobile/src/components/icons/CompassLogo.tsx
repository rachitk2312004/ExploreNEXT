import Svg, { Circle, Path, Polygon } from "react-native-svg";

type Props = { size?: number; color?: string };

export function CompassLogo({ size = 72, color = "#F4845F" }: Props) {
  return (
    <Svg width={size} height={size} viewBox="0 0 72 72" fill="none">
      <Circle cx="36" cy="36" r="34" stroke={color} strokeWidth="2" fill="rgba(255,255,255,0.12)" />
      <Circle cx="36" cy="36" r="4" fill={color} />
      <Polygon points="36,10 40,34 36,30 32,34" fill={color} />
      <Polygon points="36,62 32,38 36,42 40,38" fill="rgba(255,255,255,0.55)" />
      <Path d="M10 36 L30 36" stroke="rgba(255,255,255,0.4)" strokeWidth="1.5" />
      <Path d="M42 36 L62 36" stroke="rgba(255,255,255,0.4)" strokeWidth="1.5" />
      <Path d="M36 10 L36 26" stroke="rgba(255,255,255,0.25)" strokeWidth="1" />
      <Path d="M36 46 L36 62" stroke="rgba(255,255,255,0.25)" strokeWidth="1" />
    </Svg>
  );
}
