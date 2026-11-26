"use client";

import { Adoption } from "@/components/Adoption";
import { AppShowcase } from "@/components/AppShowcase";
import { FinalCta } from "@/components/FinalCta";
import { Footer } from "@/components/Footer";
import { Header } from "@/components/Header";
import { Hero } from "@/components/Hero";
import { HowItWorks } from "@/components/HowItWorks";
import { Intro } from "@/components/Intro";
import { NearMe } from "@/components/NearMe";
import { Services } from "@/components/Services";
import { Walking } from "@/components/Walking";
import { useDocumentTitle, useI18n } from "@/lib/i18n";

export function HomePage() {
  const { t } = useI18n();
  useDocumentTitle(t.meta.title);

  return (
    <>
      <a
        href="#main"
        className="sr-only focus:not-sr-only focus:fixed focus:top-4 focus:left-4 focus:z-[70] focus:rounded-full focus:bg-forest focus:px-4 focus:py-2 focus:text-cream"
      >
        {t.nav.skip}
      </a>
      <Header />
      <main id="main">
        <div id="top">
          <Hero />
        </div>
        <Intro />
        <Walking />
        <NearMe />
        <Adoption />
        <Services />
        <HowItWorks />
        <AppShowcase />
        <FinalCta />
      </main>
      <Footer />
    </>
  );
}
