"use client";

import { useI18n } from "@/lib/i18n";
import { PLAY_STORE_URL, androidDownloadUrl } from "@/lib/links";
import { Reveal } from "@/components/Reveal";

export function FinalCta() {
  const { t } = useI18n();

  return (
    <section id="download" className="pb-24 lg:pb-32">
      <div className="wrap">
        <Reveal className="rounded-[2rem] bg-forest px-7 py-16 text-cream sm:px-12 lg:px-16 lg:py-24">
          <h2 className="max-w-4xl font-serif text-[clamp(2.8rem,6vw,5.4rem)] leading-[0.96] tracking-[-0.03em]">
            {t.cta.title}
          </h2>
          <p className="mt-6 max-w-xl text-base leading-relaxed text-cream/75">{t.cta.body}</p>
          <a
            href={androidDownloadUrl()}
            className="mt-10 inline-flex min-h-12 items-center rounded-full bg-cream px-6 text-sm text-forest transition-colors hover:bg-mint"
            rel="noreferrer"
          >
            {t.cta.button}
          </a>
          <p className="mt-4 max-w-md text-xs leading-relaxed text-cream/60">
            {PLAY_STORE_URL ? t.cta.playNote : t.cta.releaseNote}
          </p>
        </Reveal>
      </div>
    </section>
  );
}
