import {
  StaticPageShell,
  Section,
  SubSection,
  BulletList,
  HighlightBox,
} from "@/components/layout/static-page-shell";

export default function PrivacyPage() {
  return (
    <StaticPageShell
      badge="Legal"
      title="Privacy Policy"
      subtitle="We believe your data belongs to you. Here's a plain-English explanation of what we collect, why, and how we protect it."
      lastUpdated="May 1, 2026"
    >
      <HighlightBox>
        <p>
          <strong className="text-white">Short version:</strong> We collect the minimum data needed to run
          ExploreNEXT. We never sell it. You can delete your account and all your data at any time.
        </p>
      </HighlightBox>

      <Section title="1. Information We Collect">
        <p>
          We collect information you provide directly, information we collect automatically when
          you use ExploreNEXT, and information from third-party services you connect to us.
        </p>

        <SubSection title="Information you provide">
          <BulletList
            items={[
              "Account details: name, email address, password (hashed — we never store it in plain text)",
              "Profile information: date of birth, nationality, travel interests, profile photo",
              "Identity documents for booking verification: Aadhaar number (encrypted) or Passport number (encrypted)",
              "Trip details: destinations, travel dates, traveler counts",
              "Payment information: processed and stored securely by our payment provider (Razorpay / Stripe). We never store raw card numbers.",
              "Communications: messages to partner hosts or our support team",
              "Reviews and community posts you choose to publish",
            ]}
          />
        </SubSection>

        <SubSection title="Information we collect automatically">
          <BulletList
            items={[
              "Log data: IP address, browser type, pages visited, time spent on pages",
              "Device information: device type, operating system, screen resolution",
              "Usage patterns: features used, search queries, click events (anonymized)",
              "Location: country-level location derived from IP address (we do not track precise GPS unless you explicitly grant permission)",
              "Cookies and similar technologies (see our Cookie Policy for details)",
            ]}
          />
        </SubSection>

        <SubSection title="Information from third parties">
          <BulletList
            items={[
              "Google OAuth: if you sign in with Google, we receive your name, email, and profile photo",
              "Partner hosts: booking-relevant information passed from host systems",
            ]}
          />
        </SubSection>
      </Section>

      <Section title="2. How We Use Your Information">
        <p>We use your information for the following purposes:</p>
        <BulletList
          items={[
            "Creating and managing your account",
            "Processing bookings and payments",
            "Providing personalized trip recommendations based on your interests and inventory",
            "Sending booking confirmations, trip reminders, and service updates",
            "Displaying your reviews and community posts",
            "Preventing fraud, abuse, and security incidents",
            "Improving ExploreNEXT through anonymised analytics",
            "Sending marketing emails (only with your consent; unsubscribe at any time)",
          ]}
        />
      </Section>

      <Section title="3. How We Share Your Information">
        <p>
          We do not sell, rent, or trade your personal information to third parties for their
          marketing purposes. We share your data only in these limited circumstances:
        </p>
        <BulletList
          items={[
            "With partner hosts: your name and booking details are shared with the partner when you complete a booking. We do not share your identity documents or payment details.",
            "With service providers: we use trusted vendors for payments (Razorpay/Stripe), cloud hosting (AWS), email delivery (SendGrid), and analytics (self-hosted Plausible). All vendors are bound by data processing agreements.",
            "For legal compliance: if required by law, court order, or government authority, we may disclose necessary information.",
            "In business transfers: if ExploreNEXT is acquired or merges with another company, your data may be transferred as part of that transaction. We will notify you beforehand.",
          ]}
        />
      </Section>

      <Section title="4. Data Retention">
        <p>
          We retain your data for as long as your account is active or as needed to provide services.
        </p>
        <BulletList
          items={[
            "Active account data: retained until you delete your account",
            "Booking records: retained for 7 years for tax and legal compliance",
            "Marketing preferences: retained until you withdraw consent",
            "Identity verification documents: deleted 30 days after successful verification",
            "Deleted accounts: your personal data is fully purged within 30 days of account deletion; anonymised analytics data (not linked to you) may be retained",
          ]}
        />
      </Section>

      <Section title="5. Your Rights">
        <p>
          Depending on your location, you have the following rights regarding your personal data:
        </p>
        <BulletList
          items={[
            "Access: request a copy of all personal data we hold about you",
            "Correction: update or correct inaccurate information",
            "Deletion: request deletion of your account and personal data",
            "Portability: request your data in a machine-readable format",
            "Objection: object to processing based on legitimate interests",
            "Withdrawal of consent: withdraw marketing consent at any time",
          ]}
        />
        <p className="mt-4">
          To exercise any of these rights, email us at{" "}
          <a href="mailto:privacy@explorenext.in" className="font-medium text-[#D4A853] hover:underline">
            privacy@explorenext.in
          </a>
          . We respond within 30 days.
        </p>
      </Section>

      <Section title="6. Security">
        <p>
          We take security seriously. Our measures include:
        </p>
        <BulletList
          items={[
            "TLS 1.3 encryption for all data in transit",
            "AES-256 encryption for sensitive data at rest (identity documents, payment tokens)",
            "Bcrypt password hashing with per-user salts",
            "Multi-factor authentication available on all accounts",
            "Regular third-party security audits and penetration testing",
            "Strict access controls — only engineers with business need can access production data",
          ]}
        />
      </Section>

      <Section title="7. Contact Us">
        <p>
          If you have any questions about this Privacy Policy, please contact our Data Protection
          Officer at{" "}
          <a href="mailto:privacy@explorenext.in" className="font-medium text-[#D4A853] hover:underline">
            privacy@explorenext.in
          </a>
          .
        </p>
        <p>
          ExploreNEXT Technologies Pvt. Ltd.
          <br />
          Registered in India · CIN: U63090MH2021PTC000000
        </p>
      </Section>
    </StaticPageShell>
  );
}
