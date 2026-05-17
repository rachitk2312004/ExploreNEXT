import Link from "next/link";
import { Navbar } from "@/components/layout/navbar";
import { MapPin } from "lucide-react";

interface StaticPageShellProps {
  children: React.ReactNode;
  badge?: string;
  title: string;
  subtitle?: string;
  lastUpdated?: string;
}

export function StaticPageShell({
  children,
  badge,
  title,
  subtitle,
  lastUpdated,
}: StaticPageShellProps) {
  return (
    <div className="min-h-screen bg-[#0A0E1A]">
      <Navbar variant="hero" />

      {/* Hero strip */}
      <div className="relative overflow-hidden border-b border-white/8 bg-gradient-to-b from-[#1C2340] to-[#0A0E1A] pt-28 pb-14">
        <div
          aria-hidden
          className="pointer-events-none absolute inset-0"
          style={{
            background:
              "radial-gradient(ellipse 60% 60% at 50% 0%, rgba(212,168,83,0.07), transparent 65%)",
          }}
        />
        <div className="relative mx-auto max-w-3xl px-4 text-center sm:px-6">
          {badge && (
            <span className="gold-badge mb-4 inline-block">{badge}</span>
          )}
          <h1 className="font-display text-4xl font-bold text-white sm:text-5xl">
            {title}
          </h1>
          {subtitle && (
            <p className="mx-auto mt-4 max-w-xl text-lg text-white/50">
              {subtitle}
            </p>
          )}
          {lastUpdated && (
            <p className="mt-4 font-mono-data text-xs text-white/25">
              Last updated: {lastUpdated}
            </p>
          )}
        </div>
      </div>

      {/* Content */}
      <main className="mx-auto max-w-3xl px-4 py-16 sm:px-6">{children}</main>

      {/* Minimal footer */}
      <footer className="border-t border-white/8 bg-[#0A0E1A]">
        <div className="mx-auto flex max-w-7xl flex-col items-center justify-between gap-4 px-4 py-8 sm:flex-row sm:px-6">
          <Link
            href="/"
            className="flex items-center gap-2 font-display text-lg font-bold text-white"
          >
            <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-gradient-to-br from-[#D4A853] to-[#E8614D]">
              <MapPin className="h-3.5 w-3.5 text-white" strokeWidth={2} />
            </div>
            Explore<span className="text-[#D4A853]">NEXT</span>
          </Link>
          <div className="flex flex-wrap items-center gap-5 text-xs text-white/30">
            <Link href="/privacy" className="hover:text-[#D4A853]">Privacy</Link>
            <Link href="/terms" className="hover:text-[#D4A853]">Terms</Link>
            <Link href="/cookies" className="hover:text-[#D4A853]">Cookies</Link>
            <span>© {new Date().getFullYear()} ExploreNEXT</span>
          </div>
        </div>
      </footer>
    </div>
  );
}

/* ── Prose helpers used inside page content ─────────── */
export function Section({
  title,
  children,
}: {
  title: string;
  children: React.ReactNode;
}) {
  return (
    <section className="mt-12 first:mt-0">
      <h2 className="font-display text-2xl font-bold text-white">{title}</h2>
      <div className="mt-4 space-y-4 text-[15px] leading-relaxed text-white/60">
        {children}
      </div>
    </section>
  );
}

export function SubSection({
  title,
  children,
}: {
  title: string;
  children: React.ReactNode;
}) {
  return (
    <div className="mt-6">
      <h3 className="font-semibold text-white/85">{title}</h3>
      <div className="mt-2 space-y-2 text-[15px] leading-relaxed text-white/55">
        {children}
      </div>
    </div>
  );
}

export function BulletList({ items }: { items: string[] }) {
  return (
    <ul className="space-y-2 pl-1">
      {items.map((item) => (
        <li key={item} className="flex items-start gap-2.5">
          <span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-[#D4A853]" />
          <span>{item}</span>
        </li>
      ))}
    </ul>
  );
}

export function HighlightBox({ children }: { children: React.ReactNode }) {
  return (
    <div className="rounded-2xl border border-[#D4A853]/15 bg-[#D4A853]/6 px-6 py-5 text-[15px] leading-relaxed text-white/70">
      {children}
    </div>
  );
}
