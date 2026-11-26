"use client";

import { motion, useReducedMotion } from "framer-motion";
import Image from "next/image";
import { Reveal } from "@/components/Reveal";
import { useI18n } from "@/lib/i18n";

export function Walking() {
  const { t } = useI18n();
  const reduce = useReducedMotion();

  return (
    <section id="features" className="py-8 pb-24 lg:pb-32">
      <div className="wrap grid items-center gap-12 lg:grid-cols-12 lg:gap-16">
        <Reveal className="lg:col-span-5">
          <p className="text-xs tracking-[0.2em] text-forest/70 uppercase">{t.walking.kicker}</p>
          <h2 className="mt-5 font-serif text-[clamp(2.4rem,4.5vw,4.2rem)] leading-[1.02] tracking-[-0.03em] text-forest">
            {t.walking.title}
          </h2>
          <p className="mt-6 text-base leading-relaxed text-ink/75">{t.walking.body}</p>
          <ol className="mt-8 space-y-3">
            {t.walking.points.map((point, index) => (
              <li key={point} className="flex gap-4 border-t border-ink/10 pt-3 text-sm">
                <span className="font-serif text-forest/50">0{index + 1}</span>
                <span>{point}</span>
              </li>
            ))}
          </ol>
        </Reveal>
        <div className="lg:col-span-7">
          <div className="overflow-hidden rounded-[2rem] bg-mint">
            <motion.div
              whileHover={reduce ? undefined : { scale: 1.03 }}
              transition={{ duration: 0.7, ease: [0.22, 1, 0.36, 1] }}
              className="relative aspect-[5/4]"
            >
              <Image
                src="/photos/walk-dogs.jpg"
                alt={t.walking.imageAlt}
                fill
                sizes="(min-width: 1024px) 54vw, 100vw"
                className="object-cover"
              />
            </motion.div>
          </div>
        </div>
      </div>
    </section>
  );
}
