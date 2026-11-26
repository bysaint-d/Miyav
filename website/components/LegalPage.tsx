"use client";

import { Footer } from "@/components/Footer";
import { Header } from "@/components/Header";
import { useDocumentTitle, useI18n, type Copy } from "@/lib/i18n";

type PageKey = "privacy" | "terms" | "deleteAccount";

export function LegalPage({ page }: { page: PageKey }) {
  const { t } = useI18n();
  const copy: Copy[PageKey] = t[page];
  useDocumentTitle(`${copy.title} — MIYAV`);

  return (
    <>
      <a
        href="#main"
        className="sr-only focus:not-sr-only focus:fixed focus:top-4 focus:left-4 focus:z-[70] focus:rounded-full focus:bg-forest focus:px-4 focus:py-2 focus:text-cream"
      >
        {t.nav.skip}
      </a>
      <Header />
      <main id="main" className="mx-auto w-full max-w-3xl px-6 pt-32 pb-24 md:px-10">
        <p className="text-xs tracking-[0.2em] text-forest/70 uppercase">MIYAV</p>
        <h1 className="mt-4 font-serif text-5xl tracking-tight text-forest sm:text-6xl">
          {copy.title}
        </h1>
        <div className="mt-10 space-y-5 text-base leading-relaxed text-ink/80">
          {copy.paragraphs.map((paragraph) => (
            <p key={paragraph}>{paragraph}</p>
          ))}
        </div>
      </main>
      <Footer />
    </>
  );
}
