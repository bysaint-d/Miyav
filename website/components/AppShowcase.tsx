"use client";

import Image from "next/image";
import { Reveal } from "@/components/Reveal";
import { useI18n } from "@/lib/i18n";

export function AppShowcase() {
  const { t } = useI18n();
  const screen = t.app.screen;

  return (
    <section id="app" className="py-24 lg:py-32">
      <div className="wrap grid items-center gap-14 lg:grid-cols-12">
        <Reveal className="lg:col-span-5">
          <p className="text-xs tracking-[0.2em] text-forest/70 uppercase">{t.app.kicker}</p>
          <h2 className="mt-5 font-serif text-[clamp(2.4rem,4.4vw,4.2rem)] leading-[1.02] tracking-[-0.03em] text-forest">
            {t.app.title}
          </h2>
          <p className="mt-6 text-base leading-relaxed text-ink/75">{t.app.body}</p>
        </Reveal>
        <div className="flex flex-wrap items-end justify-center gap-8 lg:col-span-7 lg:justify-end">
          <figure className="w-[min(100%,280px)]">
            <Image
              src="/app/discover.png"
              alt={t.app.shotAlt}
              width={640}
              height={1428}
              className="h-auto w-full rounded-[2rem] bg-mint"
            />
            <figcaption className="mt-3 text-center text-xs text-ink/55">{t.app.shotCaption}</figcaption>
          </figure>
          <figure className="w-[min(100%,280px)]">
            <div className="rounded-[2.2rem] bg-ink p-2.5">
              <div className="overflow-hidden rounded-[1.7rem] bg-cream">
                <div className="flex h-[520px] flex-col px-4 pt-8 pb-4">
                  <p className="font-serif text-3xl text-forest">{screen.title}</p>
                  <p className="mt-1 text-xs leading-relaxed text-ink/60">{screen.subtitle}</p>
                  <div className="mt-5 flex gap-2 text-xs">
                    <span className="rounded-full bg-forest px-3 py-1.5 text-cream">{screen.list}</span>
                    <span className="rounded-full px-3 py-1.5 ring-1 ring-ink/15">{screen.map}</span>
                  </div>
                  <div className="mt-4 space-y-3">
                    <article className="rounded-2xl bg-paper p-4">
                      <p className="text-sm font-medium">{screen.vet}</p>
                      <p className="mt-1 text-xs text-ink/60">{screen.vetNote}</p>
                    </article>
                    <article className="rounded-2xl bg-paper p-4">
                      <p className="text-sm font-medium">{screen.shop}</p>
                      <p className="mt-1 text-xs text-ink/60">{screen.shopNote}</p>
                    </article>
                  </div>
                  <ul className="mt-auto grid grid-cols-5 gap-1 pt-6 text-center text-[10px] leading-tight text-ink/55">
                    {t.app.tabs.map((tab, index) => (
                      <li key={tab} className={index === 2 ? "font-medium text-forest" : undefined}>
                        {tab}
                      </li>
                    ))}
                  </ul>
                </div>
              </div>
            </div>
            <figcaption className="mt-3 text-center text-xs text-ink/55">
              {t.app.composeCaption}
            </figcaption>
          </figure>
        </div>
      </div>
    </section>
  );
}
