"use client";

import Image from "next/image";
import { Reveal } from "@/components/Reveal";
import { useI18n } from "@/lib/i18n";

export function Adoption() {
  const { t } = useI18n();

  return (
    <section className="py-24 lg:py-32">
      <div className="wrap grid items-end gap-10 lg:grid-cols-12">
        <Reveal className="overflow-hidden rounded-[2rem] bg-mint lg:col-span-7">
          <div className="relative aspect-[5/4]">
            <Image
              src="/photos/adoption.jpg"
              alt={t.adoption.imageAlt}
              fill
              sizes="(min-width: 1024px) 54vw, 100vw"
              className="object-cover"
            />
          </div>
        </Reveal>
        <Reveal className="lg:col-span-5 lg:pb-4" delay={0.08}>
          <p className="text-xs tracking-[0.2em] text-forest/70 uppercase">{t.adoption.kicker}</p>
          <h2 className="mt-5 font-serif text-[clamp(2.4rem,4.4vw,4.2rem)] leading-[1.02] tracking-[-0.03em] text-forest">
            {t.adoption.title}
          </h2>
          <p className="mt-6 text-base leading-relaxed text-ink/75">{t.adoption.body}</p>
        </Reveal>
      </div>
    </section>
  );
}
