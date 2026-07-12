import Link from "next/link";
import { Globe, Users, Shield, Heart } from "lucide-react";
import { StaticPageShell, Section, HighlightBox } from "@/components/layout/static-page-shell";
import { Button } from "@/components/ui/button";

const milestones = [
  { year: "2021", title: "The Idea", desc: "Two travel-obsessed engineers got tired of generic itineraries and half-baked booking apps. They decided to build something better." },
  { year: "2022", title: "First Version", desc: "ExploreNEXT launched in private beta with 200 hand-picked destinations and 50 verified partner hosts." },
  { year: "2023", title: "Community First", desc: "We opened the travel feed — real stories from real explorers. Within 6 months, 40,000 members had joined." },
  { year: "2024", title: "Smart Trip Planner", desc: "Launched our Premium trip planner with AI-assisted intent parsing. Over 500,000 trips planned in the first year." },
  { year: "2025", title: "Going Global", desc: "Expanded to 190+ countries with 5,000+ verified partner hosts. 2.4M journeys booked and counting." },
];

const values = [
  { icon: Globe, title: "Depth over breadth", desc: "We'd rather deeply vet 100 destinations than superficially list 10,000. Every place on ExploreNEXT has been lived, not just listed." },
  { icon: Heart, title: "Traveler-first always", desc: "Every product decision starts with one question: does this make the traveler's experience better? Not our metrics. The traveler's experience." },
  { icon: Users, title: "Community is the product", desc: "The best travel intel comes from people who've been there. We build tools that amplify real traveler voices, not corporate copy." },
  { icon: Shield, title: "Trust is non-negotiable", desc: "Every host is personally verified. Every payment is protected. Every experience is guaranteed or your money back." },
];

const team = [
  { initials: "RK", name: "Rachit Kumar", role: "Co-Founder & CEO", bg: "from-[#D4A853] to-[#E8614D]" },
  { initials: "AS", name: "Arjun Sharma", role: "Co-Founder & CTO", bg: "from-[#E8614D] to-[#D4A853]" },
  { initials: "PM", name: "Priya Mehta", role: "Head of Design", bg: "from-[#D4A853]/80 to-[#1C2340]" },
  { initials: "VR", name: "Vikram Rao", role: "Head of Partnerships", bg: "from-[#1C2340] to-[#D4A853]/60" },
];

export default function AboutPage() {
  return (
    <StaticPageShell
      badge="Our Story"
      title="We Build for Wanderers"
      subtitle="ExploreNEXT started as a frustration and became a mission — to make travel feel as extraordinary as the destinations themselves."
    >
      {/* Mission statement */}
      <HighlightBox>
        <p className="font-display text-lg font-bold text-white">
          &ldquo;The world is extraordinary. Your travel platform should be too.&rdquo;
        </p>
        <p className="mt-2 text-sm text-white/50">
          We exist to close the gap between the travel experience you imagine and the one you actually have.
        </p>
      </HighlightBox>

      {/* Stats */}
      <div className="mt-12 grid grid-cols-2 gap-4 sm:grid-cols-4">
        {[
          { value: "2.4M+", label: "Journeys Booked" },
          { value: "190+", label: "Countries" },
          { value: "5,000+", label: "Verified Partners" },
          { value: "4.9★", label: "Avg. Rating" },
        ].map((s) => (
          <div key={s.label} className="stat-card text-center">
            <p className="font-mono-data text-2xl font-bold text-[#D4A853]">{s.value}</p>
            <p className="mt-1 text-xs text-white/40">{s.label}</p>
          </div>
        ))}
      </div>

      {/* Our story timeline */}
      <Section title="How We Got Here">
        <p>
          ExploreNEXT was born out of a simple frustration — every travel app felt the same.
          Generic recommendations, cluttered interfaces, and itineraries that clearly came from
          an algorithm that had never left its server room.
        </p>
        <p>
          We believed travelers deserved better. Not just a list of places, but a platform that
          genuinely understood the difference between a good trip and an extraordinary one.
        </p>
        <div className="mt-8 space-y-0">
          {milestones.map((m, i) => (
            <div key={m.year} className="flex gap-4">
              <div className="flex flex-col items-center">
                <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full border border-[#D4A853]/30 bg-[#D4A853]/10 font-mono-data text-xs font-bold text-[#D4A853]">
                  {m.year.slice(2)}
                </div>
                {i < milestones.length - 1 && (
                  <div className="mt-1 h-full w-px bg-[#D4A853]/12" />
                )}
              </div>
              <div className="pb-8 pt-1">
                <p className="font-mono-data text-[10px] font-bold uppercase tracking-widest text-[#D4A853]/60">{m.year}</p>
                <p className="mt-0.5 font-semibold text-white">{m.title}</p>
                <p className="mt-1 text-sm text-white/50">{m.desc}</p>
              </div>
            </div>
          ))}
        </div>
      </Section>

      {/* Values */}
      <Section title="What We Believe">
        <p>Four principles that guide every decision we make.</p>
        <div className="mt-6 grid gap-4 sm:grid-cols-2">
          {values.map((v) => (
            <div key={v.title} className="editorial-card p-5">
              <div className="mb-3 flex h-10 w-10 items-center justify-center rounded-xl bg-[#D4A853]/12">
                <v.icon className="h-5 w-5 text-[#D4A853]" strokeWidth={1.75} />
              </div>
              <p className="font-semibold text-white">{v.title}</p>
              <p className="mt-2 text-sm text-white/50">{v.desc}</p>
            </div>
          ))}
        </div>
      </Section>

      {/* Team */}
      <Section title="The People Behind It">
        <p>
          We&apos;re a team of travelers, engineers, designers, and hospitality obsessives.
          We&apos;ve collectively visited 60+ countries and still get excited every time a new destination goes live.
        </p>
        <div className="mt-6 grid grid-cols-2 gap-4 sm:grid-cols-4">
          {team.map((t) => (
            <div key={t.name} className="editorial-card p-5 text-center">
              <div className={`mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br ${t.bg} font-mono-data text-lg font-bold text-white`}>
                {t.initials}
              </div>
              <p className="mt-3 text-sm font-semibold text-white">{t.name}</p>
              <p className="mt-0.5 text-xs text-white/40">{t.role}</p>
            </div>
          ))}
        </div>
      </Section>

      {/* CTA */}
      <div className="mt-14 rounded-2xl border border-[#D4A853]/15 bg-gradient-to-r from-[#1C2340] to-[#111827] px-8 py-10 text-center">
        <p className="font-mono-data text-xs font-semibold uppercase tracking-widest text-[#D4A853]">
          Join the movement
        </p>
        <h2 className="mt-3 font-display text-3xl font-bold text-white">
          Your Next Chapter Starts Here
        </h2>
        <p className="mx-auto mt-3 max-w-md text-white/50">
          Join 2.4M+ travelers who&apos;ve already discovered what extraordinary travel actually feels like.
        </p>
        <div className="mt-7 flex flex-col items-center gap-3 sm:flex-row sm:justify-center">
          <Link href="/register">
            <Button className="bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] font-bold shadow-lg shadow-[#D4A853]/25 hover:from-[#e0b85e] hover:to-[#D4A853]">
              Start Exploring for Free
            </Button>
          </Link>
          <Link href="/register?role=partner">
            <Button variant="outline" className="border-white/15 text-white hover:bg-white/8">
              Become a Partner
            </Button>
          </Link>
        </div>
      </div>
    </StaticPageShell>
  );
}
