"use client";

import { Reveal } from "@/components/Reveal";
import { useI18n } from "@/lib/i18n";

export function HowItWorks() {
  const { t } = useI18n();

  return (
    <section id="how" className="bg-paper py-24 lg:py-32">
      <div className="wrap">
        <Reveal>
          <p className="text-xs tracking-[0.2em] text-forest/70 uppercase">{t.how.kicker}</p>
          <h2 className="mt-5 font-serif text-[clamp(2.4rem,4.6vw,4.4rem)] leading-[1.02] tracking-[-0.03em] text-forest">
            {t.how.title}
          </h2>
        </Reveal>
        <ol className="mt-16 grid gap-12 md:grid-cols-3">
          {t.how.steps.map((step, index) => (
            <li key={step.index} className="border-t border-ink/15 pt-6">
              <Reveal delay={index * 0.08}>
                <p className="font-serif text-5xl text-forest/25">{step.index}</p>
                <h3 className="mt-6 font-serif text-3xl leading-tight text-forest">{step.title}</h3>
                <p className="mt-3 text-sm leading-relaxed text-ink/70">{step.text}</p>
              </Reveal>
            </li>
          ))}
        </ol>
      </div>
    </section>
  );
}
