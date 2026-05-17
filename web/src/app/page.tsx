"use client";

import Link from "next/link";
import { Navbar } from "@/components/layout/navbar";
import { Button } from "@/components/ui/button";
import { motion } from "framer-motion";
import {
  ArrowRight,
  Globe,
  Zap,
  Shield,
  Users,
  Star,
  MapPin,
  ChevronRight,
  Play,
  Check,
  Crown,
  Sparkles,
} from "lucide-react";

/* ── Data ───────────────────────────────────────────── */

const stats = [
  { value: "2.4M+", label: "Journeys Booked" },
  { value: "190+", label: "Countries Covered" },
  { value: "97%", label: "Would Travel Again" },
  { value: "4.9★", label: "Avg. Rating" },
];

const features = [
  {
    icon: Globe,
    title: "Every destination, deeply vetted",
    desc: "We don't just list places. We live them first — so you only discover what's worth your time.",
  },
  {
    icon: Zap,
    title: "Your itinerary, your rules",
    desc: "Fully flexible plans that bend to your life, not the other way around.",
  },
  {
    icon: Shield,
    title: "Real partners, real experiences",
    desc: "Every host on ExploreNEXT is personally verified and obsessed with hospitality.",
  },
  {
    icon: Users,
    title: "Instant confirmation, zero chaos",
    desc: "Book in seconds. Travel in confidence. No surprises, no stress.",
  },
];

const destinations = [
  {
    name: "Himachal Pradesh",
    lure: "Where mountains meet eternity",
    price: "₹4,999",
    rating: 4.9,
    img: "https://images.unsplash.com/photo-1626621347467-4bf5b2b2f42e?auto=format&fit=crop&w=800&q=80",
  },
  {
    name: "Rajasthan",
    lure: "Palaces, deserts, and timeless stories",
    price: "₹5,499",
    rating: 4.8,
    img: "https://images.unsplash.com/photo-1477589457784?auto=format&fit=crop&w=800&q=80",
  },
  {
    name: "Kerala",
    lure: "God's own country, perfectly unhurried",
    price: "₹6,299",
    rating: 4.9,
    img: "https://images.unsplash.com/photo-1602216051446-390caee53d0b?auto=format&fit=crop&w=800&q=80",
  },
];

const testimonials = [
  {
    name: "Priya Mehta",
    destination: "Spiti Valley, Himachal",
    rating: 5,
    quote:
      "ExploreNEXT didn't just plan my trip — it changed how I see travel. Every detail felt curated, not cookie-cutter.",
    avatar: "PM",
  },
  {
    name: "Arjun Kapoor",
    destination: "Rann of Kutch, Gujarat",
    rating: 5,
    quote:
      "Booked in 3 minutes, arrived to a flawless experience. The host was incredible and the itinerary was spot on.",
    avatar: "AK",
  },
  {
    name: "Sneha Iyer",
    destination: "Coorg, Karnataka",
    rating: 5,
    quote:
      "I've used every major travel app. Nothing comes close. The curation here is genuinely world-class.",
    avatar: "SI",
  },
];

const plans = [
  {
    name: "Explorer",
    tagline: "For curious wanderers just getting started.",
    price: "₹0",
    period: "forever free",
    highlight: false,
    badge: null,
    cta: "Start for Free",
    ctaHref: "/register",
    features: [
      "Discover & browse destinations",
      "Community travel feed",
      "Basic trip drafts (up to 2)",
      "Save places to wishlist",
      "Write & read reviews",
    ],
    missing: [
      "Full AI trip planner",
      "Bookings & holds",
      "Priority support",
      "Exclusive partner deals",
    ],
  },
  {
    name: "Voyager Pro",
    tagline: "For travelers who plan seriously and travel often.",
    price: "₹499",
    period: "per month",
    highlight: true,
    badge: "Most Popular",
    cta: "Start 7-Day Free Trial",
    ctaHref: "/register",
    features: [
      "Everything in Explorer",
      "Full AI-powered trip planner",
      "Unlimited trip drafts",
      "Bookings, holds & confirmations",
      "Exclusive partner deals & flash sales",
      "Priority support (avg. 2h response)",
      "Weather & budget intelligence",
      "Suggest places to the community",
      "Early access to new destinations",
    ],
    missing: [],
  },
];

/* ── Component ──────────────────────────────────────── */
export default function HomePage() {
  return (
    <div className="min-h-screen bg-[#0A0E1A]">
      {/* ══ HERO ══════════════════════════════════════════ */}
      <div className="hero-editorial relative min-h-screen">
        <Navbar variant="hero" />

        {/* Subtle gold ambient glow */}
        <div
          aria-hidden
          className="pointer-events-none absolute inset-0 z-0"
          style={{
            background:
              "radial-gradient(ellipse 60% 50% at 20% 60%, rgba(212,168,83,0.07), transparent 55%), radial-gradient(ellipse 50% 40% at 80% 30%, rgba(28,35,64,0.6), transparent 50%)",
          }}
        />

        <main className="relative z-10 mx-auto max-w-7xl px-4 pb-40 pt-36 sm:px-6 lg:pt-44">
          <div className="max-w-3xl">
        <motion.p
            initial={{ opacity: 0, y: 24 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.55, ease: "easeOut" }}
            className="font-mono-data text-xs font-semibold uppercase tracking-[0.22em] text-[#D4A853]"
          >
            Premium Travel · Curated Journeys · Real Experiences
          </motion.p>

            <motion.h1
              initial={{ opacity: 0, y: 24 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.6, delay: 0.1, ease: "easeOut" }}
              className="mt-5 font-display text-5xl font-bold leading-[1.08] tracking-tight text-white sm:text-6xl lg:text-7xl"
            >
              The World Won&apos;t Wait.{" "}
              <span className="text-[#D4A853]">Neither Should You.</span>
            </motion.h1>

            <motion.p
              initial={{ opacity: 0, y: 24 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.6, delay: 0.2, ease: "easeOut" }}
              className="mt-6 max-w-2xl text-lg leading-relaxed text-white/70"
            >
              Discover handpicked journeys, curated by explorers who&apos;ve
              lived them — not algorithms that imagine them.
            </motion.p>

            <motion.div
              initial={{ opacity: 0, y: 24 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.6, delay: 0.32, ease: "easeOut" }}
              className="mt-10 flex flex-col gap-4 sm:flex-row sm:items-center"
            >
              <Link href="/register">
                <Button
                  size="lg"
                  className="group w-full bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] font-bold shadow-2xl shadow-[#D4A853]/30 hover:from-[#e0b85e] hover:to-[#D4A853] sm:w-auto"
                >
                  Start Exploring
                  <ArrowRight className="h-4 w-4 transition-transform group-hover:translate-x-1" />
                </Button>
              </Link>
              <Link href="#features">
                <Button
                  size="lg"
                  variant="outline"
                  className="w-full border-white/20 bg-white/8 text-white backdrop-blur-sm hover:bg-white/15 sm:w-auto"
                >
                  <Play className="h-4 w-4" />
                  See How It Works
                </Button>
              </Link>
            </motion.div>
          </div>
        </main>

        {/* Fade to next section */}
        <div
          aria-hidden
          className="pointer-events-none absolute bottom-0 left-0 right-0 h-40"
          style={{
            background: "linear-gradient(to bottom, transparent, #0A0E1A)",
          }}
        />
      </div>

      {/* ══ STATS STRIP ═══════════════════════════════════ */}
      <section className="border-y border-[#D4A853]/12 bg-[#111827]/80 backdrop-blur-md">
        <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
          <div className="grid grid-cols-2 gap-6 sm:grid-cols-4">
            {stats.map((s, i) => (
              <motion.div
                key={s.label}
                initial={{ opacity: 0, y: 16 }}
                whileInView={{ opacity: 1, y: 0 }}
                viewport={{ once: true }}
                transition={{ delay: i * 0.08, duration: 0.5 }}
                className="text-center"
              >
                <p className="font-mono-data text-3xl font-bold text-[#D4A853] sm:text-4xl">
                  {s.value}
                </p>
                <p className="mt-1 text-sm font-medium text-white/50">{s.label}</p>
              </motion.div>
            ))}
          </div>
        </div>
      </section>

      {/* ══ DESTINATIONS ══════════════════════════════════ */}
      <section id="destinations" className="mx-auto max-w-7xl px-4 py-24 sm:px-6">
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true }}
          className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between"
        >
          <div>
            <p className="font-mono-data text-xs font-semibold uppercase tracking-widest text-[#D4A853]">
              Trending
            </p>
            <h2 className="mt-2 font-display text-4xl font-bold text-white sm:text-5xl">
              Where Will Your Story{" "}
              <span className="text-[#D4A853]">Begin?</span>
            </h2>
          </div>
          <Link
            href="/places"
            className="flex items-center gap-1 text-sm font-medium text-[#D4A853] transition-colors hover:text-white"
          >
            Browse all places <ChevronRight className="h-4 w-4" />
          </Link>
        </motion.div>

        <div className="stagger-group mt-10 grid gap-6 sm:grid-cols-3">
          {destinations.map((d) => (
            <Link
              key={d.name}
              href="/places"
              className="luxury-card group cursor-pointer"
            >
              <div className="relative aspect-[3/4] overflow-hidden rounded-[20px]">
                <img
                  src={d.img}
                  alt={d.name}
                  className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
                />
                {/* Gradient overlay */}
                <div className="absolute inset-0 bg-gradient-to-t from-[#0A0E1A]/90 via-[#0A0E1A]/20 to-transparent" />

                {/* Rating badge */}
                <div className="absolute right-3 top-3 flex items-center gap-1 rounded-full bg-[#0A0E1A]/70 px-2.5 py-1 backdrop-blur-sm">
                  <Star className="h-3 w-3 fill-[#D4A853] text-[#D4A853]" />
                  <span className="font-mono-data text-xs font-semibold text-white">
                    {d.rating}
                  </span>
                </div>

                {/* Content */}
                <div className="absolute bottom-0 left-0 right-0 z-10 p-5">
                  <p className="font-display text-xl font-bold text-white">{d.name}</p>
                  <p className="mt-1 text-sm text-white/60">{d.lure}</p>
                  <div className="mt-3 flex items-center justify-between">
                    <p className="text-sm text-white/50">
                      from{" "}
                      <span className="font-mono-data font-semibold text-[#D4A853]">
                        {d.price}
                      </span>
                    </p>
                    <span className="flex items-center gap-1 text-xs text-[#D4A853] opacity-0 transition-opacity group-hover:opacity-100">
                      Explore <ArrowRight className="h-3 w-3" />
                    </span>
                  </div>
                </div>
              </div>
            </Link>
          ))}
        </div>
      </section>

      {/* ══ WHY EXPLORENEXT ═══════════════════════════════ */}
      <section
        id="features"
        className="border-y border-[#D4A853]/10 bg-[#111827]/60 py-24 backdrop-blur-md"
      >
        <div className="mx-auto max-w-7xl px-4 sm:px-6">
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true }}
            className="text-center"
          >
            <p className="font-mono-data text-xs font-semibold uppercase tracking-widest text-[#D4A853]">
              Why ExploreNEXT
            </p>
            <h2 className="mt-3 font-display text-4xl font-bold text-white sm:text-5xl">
              Travel Reimagined.{" "}
              <span className="text-[#D4A853]">From the Ground Up.</span>
            </h2>
            <p className="mx-auto mt-4 max-w-2xl text-lg text-white/55">
              Magazine-quality discovery meets SaaS-grade reliability — without the corporate coldness.
            </p>
          </motion.div>

          <div className="stagger-group mt-16 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {features.map((f) => (
              <article
                key={f.title}
                className="editorial-card group p-7 text-center"
              >
                <div className="mx-auto mb-5 flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-[#D4A853]/20 to-[#D4A853]/5">
                  <f.icon
                    className="h-7 w-7 text-[#D4A853] transition-transform duration-300 group-hover:scale-110"
                    strokeWidth={1.5}
                  />
                </div>
                <h3 className="font-display text-lg font-bold text-white">
                  {f.title}
                </h3>
                <p className="mt-3 text-sm leading-relaxed text-white/55">{f.desc}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      {/* ══ TESTIMONIALS ══════════════════════════════════ */}
      <section className="mx-auto max-w-7xl px-4 py-24 sm:px-6">
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true }}
          className="text-center"
        >
          <p className="font-mono-data text-xs font-semibold uppercase tracking-widest text-[#D4A853]">
            Social Proof
          </p>
          <h2 className="mt-3 font-display text-4xl font-bold text-white sm:text-5xl">
            From Wanderers Like You
          </h2>
        </motion.div>

        <div className="stagger-group mt-12 grid gap-6 sm:grid-cols-3">
          {testimonials.map((t) => (
            <article key={t.name} className="editorial-card p-7">
              {/* Stars */}
              <div className="flex gap-1">
                {Array.from({ length: t.rating }).map((_, i) => (
                  <Star
                    key={i}
                    className="h-4 w-4 fill-[#D4A853] text-[#D4A853]"
                  />
                ))}
              </div>

              <blockquote className="mt-4 text-sm leading-relaxed text-white/70">
                &ldquo;{t.quote}&rdquo;
              </blockquote>

              <div className="mt-6 flex items-center gap-3">
                <div className="flex h-10 w-10 items-center justify-center rounded-full bg-gradient-to-br from-[#D4A853] to-[#E8614D] font-mono-data text-xs font-bold text-[#0A0E1A]">
                  {t.avatar}
                </div>
                <div>
                  <p className="text-sm font-semibold text-white">{t.name}</p>
                  <p className="text-xs text-white/45">{t.destination}</p>
                </div>
              </div>
            </article>
          ))}
        </div>
      </section>

      {/* ══ PARTNER CTA BANNER ════════════════════════════ */}
      <section className="mx-4 mb-16 overflow-hidden rounded-3xl border border-[#D4A853]/20 bg-gradient-to-r from-[#1C2340] via-[#111827] to-[#1C2340] sm:mx-6 lg:mx-auto lg:max-w-7xl">
        <div className="flex flex-col items-center gap-6 px-8 py-16 text-center sm:flex-row sm:justify-between sm:text-left lg:px-16">
          <div>
            <span className="gold-badge mb-3 inline-block">For Partners</span>
            <h2 className="font-display text-3xl font-bold text-white sm:text-4xl">
              Grow Your Travel Business With Us
            </h2>
            <p className="mt-3 max-w-lg text-white/60">
              Host on ExploreNEXT. Reach 2.4M+ travelers who&apos;re ready to
              book. Join 5,000+ verified partners already growing with us.
            </p>
          </div>
          <div className="flex shrink-0 flex-col gap-3 sm:items-end">
            <Link href="/register?role=partner">
              <Button
                size="lg"
                className="bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] font-bold shadow-lg shadow-[#D4A853]/30 hover:from-[#e0b85e] hover:to-[#D4A853]"
              >
                Become a Partner
                <ArrowRight className="h-4 w-4" />
              </Button>
            </Link>
            <p className="text-xs text-white/35">Free to join · No monthly fees</p>
          </div>
        </div>
      </section>

      {/* ══ PRICING ═══════════════════════════════════════ */}
      <section id="pricing" className="mx-auto max-w-7xl px-4 py-24 sm:px-6">
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true }}
          className="text-center"
        >
          <p className="font-mono-data text-xs font-semibold uppercase tracking-widest text-[#D4A853]">
            Pricing
          </p>
          <h2 className="mt-3 font-display text-4xl font-bold text-white sm:text-5xl">
            Choose Your Pace
          </h2>
          <p className="mx-auto mt-4 max-w-xl text-lg text-white/50">
            No lock-ins. No hidden fees. Cancel anytime. Start free and upgrade when the world starts calling.
          </p>
        </motion.div>

        <div className="mx-auto mt-14 grid max-w-4xl gap-6 sm:grid-cols-2">
          {plans.map((plan, i) => (
            <motion.div
              key={plan.name}
              initial={{ opacity: 0, y: 20 }}
              whileInView={{ opacity: 1, y: 0 }}
              viewport={{ once: true }}
              transition={{ delay: i * 0.1 }}
              className="relative flex flex-col"
            >
              {/* Popular glow ring */}
              {plan.highlight && (
                <div
                  aria-hidden
                  className="pointer-events-none absolute -inset-px rounded-[22px]"
                  style={{
                    background:
                      "linear-gradient(135deg, rgba(212,168,83,0.5) 0%, rgba(232,97,77,0.3) 50%, rgba(212,168,83,0.4) 100%)",
                    padding: "1px",
                    WebkitMask:
                      "linear-gradient(#fff 0 0) content-box, linear-gradient(#fff 0 0)",
                    WebkitMaskComposite: "xor",
                    maskComposite: "exclude",
                  }}
                />
              )}

              <div
                className={`flex flex-1 flex-col rounded-[20px] border p-8 ${
                  plan.highlight
                    ? "border-[#D4A853]/30 bg-gradient-to-b from-[#1C2340] to-[#111827]"
                    : "border-white/8 bg-[#111827]/60"
                }`}
              >
                {/* Badge */}
                {plan.badge && (
                  <span className="gold-badge mb-4 self-start">{plan.badge} ✦</span>
                )}

                {/* Plan name + tagline */}
                <div className="flex items-center gap-2">
                  {plan.highlight ? (
                    <Crown className="h-5 w-5 text-[#D4A853]" strokeWidth={1.75} />
                  ) : (
                    <Sparkles className="h-5 w-5 text-white/35" strokeWidth={1.75} />
                  )}
                  <h3
                    className={`font-display text-xl font-bold ${
                      plan.highlight ? "text-white" : "text-white/80"
                    }`}
                  >
                    {plan.name}
                  </h3>
                </div>
                <p className="mt-2 text-sm text-white/45">{plan.tagline}</p>

                {/* Price */}
                <div className="mt-6 flex items-baseline gap-2">
                  <span
                    className={`font-mono-data text-5xl font-bold ${
                      plan.highlight ? "text-[#D4A853]" : "text-white/60"
                    }`}
                  >
                    {plan.price}
                  </span>
                  <span className="text-sm text-white/35">/{plan.period}</span>
                </div>

                {/* CTA */}
                <Link href={plan.ctaHref} className="mt-7">
                  <Button
                    className={`w-full ${
                      plan.highlight
                        ? "bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] font-bold shadow-lg shadow-[#D4A853]/25 hover:from-[#e0b85e] hover:to-[#D4A853]"
                        : "border border-white/12 bg-white/6 text-white hover:bg-white/12"
                    }`}
                    size="lg"
                  >
                    {plan.cta}
                    {plan.highlight && <ArrowRight className="h-4 w-4" />}
                  </Button>
                </Link>

                {/* Divider */}
                <hr className="my-7 border-white/8" />

                {/* Included features */}
                <ul className="flex-1 space-y-3">
                  {plan.features.map((f) => (
                    <li key={f} className="flex items-start gap-2.5">
                      <Check
                        className={`mt-0.5 h-4 w-4 shrink-0 ${
                          plan.highlight ? "text-[#D4A853]" : "text-emerald-400/70"
                        }`}
                        strokeWidth={2.5}
                      />
                      <span className="text-sm text-white/70">{f}</span>
                    </li>
                  ))}
                  {plan.missing.map((f) => (
                    <li key={f} className="flex items-start gap-2.5 opacity-35">
                      <span className="mt-0.5 h-4 w-4 shrink-0 text-center text-xs text-white/40">
                        —
                      </span>
                      <span className="text-sm text-white/40 line-through">{f}</span>
                    </li>
                  ))}
                </ul>
              </div>
            </motion.div>
          ))}
        </div>

        {/* Fine print */}
        <p className="mt-8 text-center text-xs text-white/25">
          All plans include SSL security, 24/7 uptime, and our traveler satisfaction guarantee.
          Voyager Pro billed monthly — cancel anytime with one click.
        </p>
      </section>

      {/* ══ NEWSLETTER ════════════════════════════════════ */}
      <section className="mx-auto max-w-3xl px-4 py-16 text-center sm:px-6">
        <p className="font-mono-data text-xs font-semibold uppercase tracking-widest text-[#D4A853]">
          Stay Inspired
        </p>
        <h2 className="mt-3 font-display text-3xl font-bold text-white">
          Get Curated Drops Weekly
        </h2>
        <p className="mt-3 text-white/55">
          Handpicked destinations, exclusive deals, and travel intel — direct to your inbox every Thursday.
        </p>
        <form
          onSubmit={(e) => e.preventDefault()}
          className="mx-auto mt-8 flex max-w-md flex-col gap-3 sm:flex-row"
        >
          <input
            type="email"
            placeholder="your@email.com"
            className="input-glow flex-1 rounded-xl border border-white/10 bg-white/5 px-4 py-3 text-sm text-white placeholder-white/30 backdrop-blur-sm focus:outline-none"
          />
          <Button className="bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] font-bold hover:from-[#e0b85e] hover:to-[#D4A853]">
            Subscribe
          </Button>
        </form>
        <p className="mt-3 text-xs text-white/30">No spam. Unsubscribe anytime.</p>
      </section>

      {/* ══ FOOTER ════════════════════════════════════════ */}
      <footer className="border-t border-white/8 bg-[#0A0E1A]">
        <div className="mx-auto max-w-7xl px-4 py-16 sm:px-6">
          <div className="grid gap-12 sm:grid-cols-2 lg:grid-cols-4">
            {/* Brand */}
            <div>
              <div className="flex items-center gap-2.5 font-display text-xl font-bold text-white">
                <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-[#D4A853] to-[#E8614D]">
                  <MapPin className="h-4 w-4 text-white" strokeWidth={2} />
                </div>
                Explore<span className="text-[#D4A853]">NEXT</span>
              </div>
              <p className="mt-4 text-sm leading-relaxed text-white/45">
                ExploreNEXT — Because the Next Chapter Should Be Extraordinary.
              </p>
            </div>

            {/* Explore */}
            <div>
              <h3 className="text-xs font-bold uppercase tracking-widest text-white/40">
                Explore
              </h3>
              <ul className="mt-4 space-y-2.5">
                {[
                  { label: "Destinations", href: "/places" },
                  { label: "Experiences", href: "/explore" },
                  { label: "Community", href: "/feed" },
                ].map((l) => (
                  <li key={l.label}>
                    <Link
                      href={l.href}
                      className="text-sm text-white/55 transition-colors hover:text-[#D4A853]"
                    >
                      {l.label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            {/* Company */}
            <div>
              <h3 className="text-xs font-bold uppercase tracking-widest text-white/40">
                Company
              </h3>
              <ul className="mt-4 space-y-2.5">
                {[
                  { label: "About", href: "/about" },
                  { label: "Careers", href: "/careers" },
                  { label: "Partners", href: "/register?role=partner" },
                ].map((l) => (
                  <li key={l.label}>
                    <Link
                      href={l.href}
                      className="text-sm text-white/55 transition-colors hover:text-[#D4A853]"
                    >
                      {l.label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            {/* Legal */}
            <div>
              <h3 className="text-xs font-bold uppercase tracking-widest text-white/40">
                Legal
              </h3>
              <ul className="mt-4 space-y-2.5">
                {[
                  { label: "Privacy Policy", href: "/privacy" },
                  { label: "Terms of Service", href: "/terms" },
                  { label: "Cookie Policy", href: "/cookies" },
                ].map((l) => (
                  <li key={l.label}>
                    <Link
                      href={l.href}
                      className="text-sm text-white/55 transition-colors hover:text-[#D4A853]"
                    >
                      {l.label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          </div>

          <div className="mt-16 flex flex-col items-center justify-between gap-4 border-t border-white/8 pt-8 sm:flex-row">
            <p className="text-xs text-white/30">
              © {new Date().getFullYear()} ExploreNEXT. All rights reserved.
            </p>
            <p className="text-xs text-white/30">
              Plan boldly. Travel kindly. ✦
            </p>
          </div>
        </div>
      </footer>
    </div>
  );
}
