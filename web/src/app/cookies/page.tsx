import {
  StaticPageShell,
  Section,
  SubSection,
  BulletList,
  HighlightBox,
} from "@/components/layout/static-page-shell";

const cookieTable = [
  {
    name: "session_id",
    type: "Essential",
    purpose: "Keeps you logged in during your browsing session",
    duration: "Session",
  },
  {
    name: "accessToken",
    type: "Essential",
    purpose: "Authenticates your API requests securely",
    duration: "Up to 30 days (if Remember Me is on)",
  },
  {
    name: "csrf_token",
    type: "Essential",
    purpose: "Protects against cross-site request forgery attacks",
    duration: "Session",
  },
  {
    name: "currency_pref",
    type: "Preference",
    purpose: "Remembers your currency and language preferences",
    duration: "1 year",
  },
  {
    name: "theme",
    type: "Preference",
    purpose: "Stores your light/dark mode preference",
    duration: "1 year",
  },
  {
    name: "_plausible_*",
    type: "Analytics",
    purpose: "Privacy-friendly page analytics (no cross-site tracking, no fingerprinting)",
    duration: "Session",
  },
  {
    name: "_ga, _gid",
    type: "Analytics",
    purpose: "Google Analytics — used only if you accept analytics cookies",
    duration: "Up to 2 years",
  },
];

const typeColors: Record<string, string> = {
  Essential: "bg-[#D4A853]/12 text-[#D4A853] border-[#D4A853]/25",
  Preference: "bg-violet-500/12 text-violet-400 border-violet-500/20",
  Analytics: "bg-emerald-500/12 text-emerald-400 border-emerald-500/20",
  Marketing: "bg-[#E8614D]/12 text-[#E8614D] border-[#E8614D]/20",
};

export default function CookiesPage() {
  return (
    <StaticPageShell
      badge="Legal"
      title="Cookie Policy"
      subtitle="We use cookies to make ExploreNEXT work. Here's an honest breakdown of what we set and why."
      lastUpdated="May 1, 2026"
    >
      <HighlightBox>
        <p>
          <strong className="text-white">Short version:</strong> We use essential cookies to keep you
          logged in and protect your account. We use analytics cookies (privacy-friendly, no
          fingerprinting) to improve the platform. We don&apos;t use advertising or cross-site
          tracking cookies.
        </p>
      </HighlightBox>

      <Section title="1. What Are Cookies?">
        <p>
          Cookies are small text files stored on your device when you visit a website. They help
          websites remember information about your visit — like whether you&apos;re logged in — so
          you don&apos;t have to re-enter it every time.
        </p>
        <p>
          ExploreNEXT uses cookies and similar technologies (localStorage, sessionStorage) to
          provide a secure, personalised experience.
        </p>
      </Section>

      <Section title="2. Types of Cookies We Use">
        <SubSection title="Essential cookies">
          <p>
            These are required for ExploreNEXT to function. They cannot be disabled.
            They include authentication tokens, session identifiers, and security tokens.
            Without these, you wouldn&apos;t be able to log in or make bookings.
          </p>
        </SubSection>

        <SubSection title="Preference cookies">
          <p>
            These remember your choices — like your currency, language, or dark mode preference —
            so you don&apos;t have to reset them each visit. You can clear these by clearing
            your browser&apos;s cookies.
          </p>
        </SubSection>

        <SubSection title="Analytics cookies">
          <p>
            We use <strong className="text-white">Plausible Analytics</strong> (privacy-friendly,
            GDPR-compliant, no cross-site tracking, no fingerprinting) by default. We also offer
            opt-in Google Analytics for deeper insights. Analytics cookies help us understand
            which features are used and how to improve the platform.
          </p>
        </SubSection>

        <SubSection title="No advertising cookies">
          <p>
            We do not use advertising networks or third-party tracking pixels. We do not build
            advertising profiles based on your browsing behaviour. We will never use cookies to
            target you with ads outside ExploreNEXT.
          </p>
        </SubSection>
      </Section>

      <Section title="3. Cookie Reference Table">
        <div className="mt-4 overflow-x-auto rounded-2xl border border-white/8">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-white/8 bg-white/4">
                <th className="px-4 py-3 text-left text-xs font-bold uppercase tracking-wide text-white/40">Cookie</th>
                <th className="px-4 py-3 text-left text-xs font-bold uppercase tracking-wide text-white/40">Type</th>
                <th className="px-4 py-3 text-left text-xs font-bold uppercase tracking-wide text-white/40">Purpose</th>
                <th className="px-4 py-3 text-left text-xs font-bold uppercase tracking-wide text-white/40 whitespace-nowrap">Duration</th>
              </tr>
            </thead>
            <tbody>
              {cookieTable.map((row, i) => (
                <tr
                  key={row.name}
                  className={`border-b border-white/6 last:border-0 ${i % 2 === 0 ? "" : "bg-white/2"}`}
                >
                  <td className="px-4 py-3">
                    <span className="font-mono-data text-xs text-[#D4A853]">{row.name}</span>
                  </td>
                  <td className="px-4 py-3">
                    <span className={`rounded-full border px-2.5 py-0.5 text-[10px] font-bold ${typeColors[row.type] ?? ""}`}>
                      {row.type}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-white/55">{row.purpose}</td>
                  <td className="whitespace-nowrap px-4 py-3 text-white/40">{row.duration}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Section>

      <Section title="4. Managing Your Cookie Preferences">
        <p>You have several options to manage cookies:</p>

        <SubSection title="Browser settings">
          <p>
            Most browsers let you view, delete, and block cookies through their settings.
            Note that blocking essential cookies will prevent you from logging in.
          </p>
          <BulletList
            items={[
              "Chrome: Settings → Privacy and security → Cookies and other site data",
              "Firefox: Settings → Privacy & Security → Cookies and Site Data",
              "Safari: Settings → Privacy → Manage Website Data",
              "Edge: Settings → Cookies and site permissions → Cookies and site data",
            ]}
          />
        </SubSection>

        <SubSection title="Opt-out of analytics">
          <p>
            To opt out of Google Analytics across all sites, install the{" "}
            <a
              href="https://tools.google.com/dlpage/gaoptout"
              target="_blank"
              rel="noopener noreferrer"
              className="font-medium text-[#D4A853] hover:underline"
            >
              Google Analytics opt-out browser add-on
            </a>
            . Plausible Analytics does not use persistent cookies and doesn&apos;t require an opt-out.
          </p>
        </SubSection>
      </Section>

      <Section title="5. Changes to This Policy">
        <p>
          We may update this Cookie Policy when we add new features or change our analytics
          approach. We&apos;ll notify you of significant changes through the platform.
        </p>
      </Section>

      <Section title="6. Contact">
        <p>
          Questions about our cookie practices? Email{" "}
          <a href="mailto:privacy@explorenext.in" className="font-medium text-[#D4A853] hover:underline">
            privacy@explorenext.in
          </a>
          .
        </p>
      </Section>
    </StaticPageShell>
  );
}
