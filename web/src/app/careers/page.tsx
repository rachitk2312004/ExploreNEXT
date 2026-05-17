import Link from "next/link";
import { MapPin, Briefcase, Globe, Heart, Zap, Users } from "lucide-react";
import {
  StaticPageShell,
  Section,
  HighlightBox,
} from "@/components/layout/static-page-shell";
import { Button } from "@/components/ui/button";

const perks = [
  { icon: Globe, title: "Work from anywhere", desc: "Fully remote-first team. We hire globally and trust you to do great work wherever you are happiest." },
  { icon: MapPin, title: "Annual travel stipend", desc: "₹80,000/year to explore new destinations — because we hire travelers to build for travelers." },
  { icon: Heart, title: "Health & wellness", desc: "Comprehensive health cover for you and your family, plus ₹12,000/year wellness budget." },
  { icon: Zap, title: "Learning budget", desc: "₹40,000/year for courses, conferences, and books. Grow fast; we'll fund it." },
  { icon: Users, title: "Team retreats", desc: "Twice-a-year team retreats to destinations we help our users explore. Work and play, together." },
  { icon: Briefcase, title: "Equity from day one", desc: "Every full-time team member gets meaningful equity. We're building something big — you should own a piece of it." },
];

const openRoles = [
  {
    title: "Senior Frontend Engineer",
    team: "Product",
    location: "Remote · India",
    type: "Full-time",
    tag: "Engineering",
  },
  {
    title: "Product Designer (UI/UX)",
    team: "Design",
    location: "Remote · Anywhere",
    type: "Full-time",
    tag: "Design",
  },
  {
    title: "Backend Engineer — Bookings Platform",
    team: "Engineering",
    location: "Remote · India / SE Asia",
    type: "Full-time",
    tag: "Engineering",
  },
  {
    title: "Partner Success Manager",
    team: "Partnerships",
    location: "Remote · India",
    type: "Full-time",
    tag: "Business",
  },
  {
    title: "Growth & Performance Marketing",
    team: "Marketing",
    location: "Remote · India",
    type: "Full-time",
    tag: "Marketing",
  },
];

const tagColors: Record<string, string> = {
  Engineering: "bg-[#D4A853]/12 text-[#D4A853] border-[#D4A853]/20",
  Design: "bg-[#E8614D]/12 text-[#E8614D] border-[#E8614D]/20",
  Business: "bg-emerald-500/12 text-emerald-400 border-emerald-500/20",
  Marketing: "bg-violet-500/12 text-violet-400 border-violet-500/20",
};

export default function CareersPage() {
  return (
    <StaticPageShell
      badge="We're Hiring"
      title="Build the Future of Travel"
      subtitle="We're a small team doing outsized work. If you love travel, care deeply about craft, and want to build something that genuinely matters — read on."
    >
      <HighlightBox>
        <p className="font-display text-lg font-bold text-white">
          We don&apos;t just build for travelers. We are travelers.
        </p>
        <p className="mt-2 text-sm text-white/50">
          Every person who joins ExploreNEXT is expected to explore — not just our product, but the world.
          We believe the best travel product is built by people who actually travel.
        </p>
      </HighlightBox>

      {/* Perks */}
      <Section title="Why ExploreNEXT">
        <p>We work hard, travel often, and ship things we&apos;re proud of. Here&apos;s what that looks like in practice.</p>
        <div className="mt-6 grid gap-4 sm:grid-cols-2">
          {perks.map((p) => (
            <div key={p.title} className="editorial-card p-5">
              <div className="mb-3 flex h-10 w-10 items-center justify-center rounded-xl bg-[#D4A853]/10">
                <p.icon className="h-5 w-5 text-[#D4A853]" strokeWidth={1.75} />
              </div>
              <p className="font-semibold text-white">{p.title}</p>
              <p className="mt-1.5 text-sm text-white/50">{p.desc}</p>
            </div>
          ))}
        </div>
      </Section>

      {/* Our hiring philosophy */}
      <Section title="How We Hire">
        <p>
          We keep our process simple and respectful of your time. No take-home projects that take
          30 hours. No algorithm puzzle rounds. We hire for craft, curiosity, and character.
        </p>
        <div className="mt-4 space-y-0">
          {[
            { step: "01", title: "Intro call (30 min)", desc: "We learn about you, you learn about us. No tricks, just conversation." },
            { step: "02", title: "Work sample (1–2 hrs)", desc: "A focused, realistic task related to your role. We pay for your time." },
            { step: "03", title: "Team interview (60 min)", desc: "Meet 2–3 people you'd work with daily. Ask us hard questions — we will too." },
            { step: "04", title: "Offer & onboarding", desc: "We move fast. Reference checks + offer within 5 business days of your final interview." },
          ].map((s, i) => (
            <div key={s.step} className="flex gap-4">
              <div className="flex flex-col items-center">
                <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full border border-[#D4A853]/25 bg-[#D4A853]/8 font-mono-data text-xs font-bold text-[#D4A853]">
                  {s.step}
                </div>
                {i < 3 && <div className="mt-1 h-full w-px bg-[#D4A853]/10" />}
              </div>
              <div className="pb-6 pt-1">
                <p className="font-semibold text-white">{s.title}</p>
                <p className="mt-1 text-sm text-white/50">{s.desc}</p>
              </div>
            </div>
          ))}
        </div>
      </Section>

      {/* Open roles */}
      <Section title="Open Positions">
        <p>
          We&apos;re hiring across engineering, design, and business. All roles are remote-first.
        </p>
        <div className="mt-6 space-y-3">
          {openRoles.map((role) => (
            <div
              key={role.title}
              className="flex flex-col justify-between gap-4 rounded-2xl border border-white/8 bg-white/4 p-5 transition hover:border-[#D4A853]/20 sm:flex-row sm:items-center"
            >
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <span
                    className={`rounded-full border px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wide ${tagColors[role.tag] ?? ""}`}
                  >
                    {role.tag}
                  </span>
                </div>
                <p className="mt-2 font-semibold text-white">{role.title}</p>
                <p className="mt-1 text-sm text-white/40">
                  {role.location} · {role.type}
                </p>
              </div>
              <Link href={`mailto:careers@explorenext.in?subject=${encodeURIComponent(role.title)}`}>
                <Button
                  size="sm"
                  className="shrink-0 bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] font-bold hover:from-[#e0b85e] hover:to-[#D4A853]"
                >
                  Apply →
                </Button>
              </Link>
            </div>
          ))}
        </div>
        <p className="mt-6 text-sm text-white/40">
          Don&apos;t see a fit?{" "}
          <Link href="mailto:careers@explorenext.in" className="font-medium text-[#D4A853] hover:underline">
            Send us your resume anyway.
          </Link>{" "}
          We keep strong profiles on file and reach out when the right role opens.
        </p>
      </Section>
    </StaticPageShell>
  );
}
