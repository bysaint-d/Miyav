"use client";

import Image from "next/image";
import { Reveal } from "@/components/Reveal";
import { useI18n } from "@/lib/i18n";

const photos = ["/photos/vet.jpg", "/photos/cat.jpg", "/photos/nearby.jpg"] as const;

export function Services() {
  const { t } = useI18n();

  return (
    <section className="pb-24 lg:pb-32">
      <div className="wrap">
        <Reveal className="max-w-3xl">
          <p className="text-xs tracking-[0.2em] text-forest/70 uppercase">{t.services.kicker}</p>
          <h2 className="mt-5 font-serif text-[clamp(2.4rem,4.6vw,4.4rem)] leading-[1.02] tracking-[-0.03em] text-forest">
            {t.services.title}
          </h2>
          <p className="mt-6 text-base leading-relaxed text-ink/75">{t.services.body}</p>
        </Reveal>
        <ul className="mt-14 grid gap-8 md:grid-cols-3">
          {t.services.items.map((item, index) => (
            <li key={item.title}>
              <Reveal delay={index * 0.08}>
                <div className="overflow-hidden rounded-[1.75rem] bg-mint">
                  <div className="relative aspect-[3/4]">
                    <Image
                      src={photos[index] ?? photos[0]}
                      alt={item.imageAlt}
                      fill
                      sizes="(min-width: 768px) 30vw, 100vw"
                      className="object-cover transition duration-700 ease-out hover:scale-[1.03] motion-reduce:transition-none motion-reduce:hover:scale-100"
                    />
                  </div>
                </div>
                <h3 className="mt-5 font-serif text-3xl text-forest">{item.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-ink/70">{item.text}</p>
              </Reveal>
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
}
