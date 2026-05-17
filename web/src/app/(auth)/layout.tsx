import Link from "next/link";
import { Compass } from "lucide-react";
import { AuthShowcase } from "@/components/design/auth-showcase";
import { CinematicBackground } from "@/components/design/cinematic-background";
import { FloatingParticles } from "@/components/design/floating-particles";

export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="grid min-h-screen bg-background lg:grid-cols-2">
      <AuthShowcase />
      <div className="relative flex min-h-screen flex-col items-center justify-center overflow-hidden px-4 py-12">
        <div className="absolute inset-0 lg:hidden">
          <CinematicBackground />
          <FloatingParticles />
          <div className="absolute inset-0 bg-background/80 backdrop-blur-sm" />
        </div>
        <Link
          href="/"
          className="relative z-10 mb-8 flex items-center gap-2 font-display text-xl font-bold text-white lg:hidden"
        >
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-[#D4A853] to-[#E8614D]">
            <Compass className="h-4 w-4 text-white" strokeWidth={2} />
          </div>
          Explore<span className="text-[#D4A853]">NEXT</span>
        </Link>
        <div className="relative z-10 w-full max-w-md">{children}</div>
      </div>
    </div>
  );
}
