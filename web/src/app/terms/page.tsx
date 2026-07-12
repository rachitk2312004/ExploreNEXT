import {
  StaticPageShell,
  Section,
  SubSection,
  BulletList,
  HighlightBox,
} from "@/components/layout/static-page-shell";

export default function TermsPage() {
  return (
    <StaticPageShell
      badge="Legal"
      title="Terms of Service"
      subtitle="By using ExploreNEXT, you agree to these terms. We've written them in plain English — no legalese."
      lastUpdated="May 1, 2026"
    >
      <HighlightBox>
        <p>
          <strong className="text-white">Important:</strong> These Terms of Service (&ldquo;Terms&rdquo;)
          constitute a legally binding agreement between you and ExploreNEXT Technologies Pvt. Ltd.
          Please read them carefully before using the platform.
        </p>
      </HighlightBox>

      <Section title="1. Acceptance of Terms">
        <p>
          By accessing or using ExploreNEXT (&ldquo;the Platform&rdquo;, &ldquo;we&rdquo;,
          &ldquo;us&rdquo;, &ldquo;our&rdquo;), you agree to be bound by these Terms and our
          Privacy Policy. If you are using ExploreNEXT on behalf of an organisation, you
          represent that you have authority to bind that organisation to these Terms.
        </p>
        <p>
          You must be at least 18 years of age to create an account and make bookings.
        </p>
      </Section>

      <Section title="2. Your Account">
        <SubSection title="Registration">
          <p>You must provide accurate, complete information when creating your account. You are responsible for:</p>
          <BulletList
            items={[
              "Keeping your password secure and not sharing it with others",
              "All activity that occurs under your account",
              "Notifying us immediately at support@explorenext.in if you suspect unauthorised access",
            ]}
          />
        </SubSection>

        <SubSection title="Account termination">
          <p>
            You may request account closure by contacting ExploreNEXT support. Self-service
            account deletion from Settings is not currently available.
            We may suspend or terminate your account if you violate these Terms, engage in fraud,
            or use the platform in a way that harms other users or our partners.
          </p>
        </SubSection>
      </Section>

      <Section title="3. Bookings & Payments">
        <SubSection title="How bookings work">
          <BulletList
            items={[
              "When you book through ExploreNEXT, you enter into a contract directly with the partner host",
              "ExploreNEXT acts as a disclosed agent of the partner for payment collection",
              "Booking confirmation is sent to your registered email address",
              "All prices are displayed in Indian Rupees (₹) inclusive of applicable taxes unless stated otherwise",
            ]}
          />
        </SubSection>

        <SubSection title="Cancellations & refunds">
          <BulletList
            items={[
              "Cancellation policies vary by partner and listing — always review before booking",
              "Full refunds are available within 24 hours of booking for stays more than 7 days away",
              "ExploreNEXT Guarantee: if a host cancels within 48 hours of check-in, we will provide a full refund and alternative accommodation assistance",
              "Refunds are processed within 5–7 business days to your original payment method",
            ]}
          />
        </SubSection>

        <SubSection title="Service fees">
          <p>
            ExploreNEXT charges a platform fee (typically 5–10% of booking value) displayed
            clearly at checkout. No hidden charges — the total shown at checkout is what you pay.
          </p>
        </SubSection>
      </Section>

      <Section title="4. Traveler Responsibilities">
        <p>As a traveler using ExploreNEXT, you agree to:</p>
        <BulletList
          items={[
            "Provide accurate identity information for verification purposes",
            "Comply with all laws, regulations, and host rules at each destination",
            "Treat partner hosts, their properties, and staff with respect",
            "Not use the platform for illegal activities, money laundering, or fraud",
            "Leave honest, accurate reviews — not reviews for commercial purposes",
            "Not attempt to circumvent ExploreNEXT's platform by conducting bookings off-platform to avoid fees",
          ]}
        />
      </Section>

      <Section title="5. Partner Host Terms">
        <p>
          Partner hosts have separate terms governed by the Partner Agreement signed during
          onboarding. Key obligations include:
        </p>
        <BulletList
          items={[
            "Listing only properties and experiences you are legally authorised to offer",
            "Maintaining accurate listing descriptions, photos, and pricing",
            "Honouring confirmed bookings — cancellations within 48 hours of check-in may result in account suspension",
            "Complying with all applicable hospitality, safety, and tax regulations",
            "Maintaining appropriate insurance for your listed properties",
          ]}
        />
      </Section>

      <Section title="6. Intellectual Property">
        <p>
          ExploreNEXT and its content (logos, design, software, copy) are owned by ExploreNEXT
          Technologies Pvt. Ltd. and protected by Indian and international intellectual property laws.
        </p>
        <p>
          When you post reviews, photos, or community content, you grant ExploreNEXT a
          non-exclusive, royalty-free, worldwide licence to use, display, and distribute that
          content on the platform for the purpose of providing our services. You retain
          ownership of your content.
        </p>
      </Section>

      <Section title="7. Limitation of Liability">
        <p>
          ExploreNEXT is a marketplace platform and is not the provider of travel services. We are
          not liable for:
        </p>
        <BulletList
          items={[
            "Acts or omissions of partner hosts",
            "Injuries, property damage, or losses occurring during travel",
            "Force majeure events (natural disasters, government restrictions, etc.)",
            "Inaccuracies in partner-provided listing information",
          ]}
        />
        <p>
          Our maximum liability to you for any claim is limited to the amount you paid for the
          specific booking in question.
        </p>
      </Section>

      <Section title="8. Governing Law">
        <p>
          These Terms are governed by and construed in accordance with the laws of India.
          Any disputes shall be subject to the exclusive jurisdiction of the courts in Mumbai,
          Maharashtra.
        </p>
      </Section>

      <Section title="9. Changes to These Terms">
        <p>
          We may update these Terms from time to time. We will notify you of material changes
          by email and by displaying a notice on the platform. Continued use of ExploreNEXT
          after changes constitutes acceptance of the revised Terms.
        </p>
      </Section>

      <Section title="10. Contact">
        <p>
          For questions about these Terms, contact us at{" "}
          <a href="mailto:legal@explorenext.in" className="font-medium text-[#D4A853] hover:underline">
            legal@explorenext.in
          </a>
          .
        </p>
      </Section>
    </StaticPageShell>
  );
}
