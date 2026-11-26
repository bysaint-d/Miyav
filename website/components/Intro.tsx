"use client";

import { Reveal } from "@/components/Reveal";
import { useI18n } from "@/lib/i18n";

export function Intro() {
  const { t } = useI18n();

  return (
    <section id="about" className="border-t border-ink/10 py-24 lg:py-32">
      <div className="wrap">
        <Reveal>
          <p className="text-xs tracking-[0.2em] text-forest/70 uppercase">{t.intro.kicker}</p>
          <h2 className="mt-5 max-w-4xl font-serif text-[clamp(2.4rem,5vw,4.6rem)] leading-[1.02] tracking-[-0.03em] text-forest">
            {t.intro.title}
          </h2>
          <p className="mt-8 max-w-2xl text-lg leading-relaxed text-ink/75">{t.intro.body}</p>
          <p className="mt-4 max-w-2xl text-sm leading-relaxed text-ink/55">{t.intro.places}</p>
        </Reveal>
        <ol className="mt-16 grid gap-px overflow-hidden rounded-[1.75rem] border border-ink/10 bg-ink/10 md:grid-cols-3">
          {t.intro.items.map((item, index) => (
            <li key={item.index} className="bg-cream p-7 lg:p-9">
              <Reveal delay={index * 0.08}>
                <p className="font-serif text-sm text-forest/60">{item.index}</p>
                <h3 className="mt-6 font-serif text-3xl text-forest">{item.title}</h3>
                <p className="mt-3 text-sm leading-relaxed text-ink/70">{item.text}</p>
              </Reveal>
            </li>
          ))}
        </ol>
      </div>
    </section>
  );
}
