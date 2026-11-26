"use client";

import { motion, useReducedMotion, useScroll, useTransform } from "framer-motion";
import Image from "next/image";
import Link from "next/link";
import { useRef } from "react";
import { useI18n } from "@/lib/i18n";

const ease = [0.22, 1, 0.36, 1] as const;

export function Hero() {
  const { t } = useI18n();
  const reduce = useReducedMotion();
  const frame = useRef<HTMLDivElement>(null);
  const { scrollYProgress } = useScroll({
    target: frame,
    offset: ["start start", "end start"],
  });
  const y = useTransform(scrollYProgress, [0, 1], reduce ? [0, 0] : [0, 48]);

  const item = {
    hidden: reduce ? { opacity: 1, y: 0 } : { opacity: 0, y: 26 },
    show: { opacity: 1, y: 0, transition: { duration: 0.8, ease } },
  };

  return (
    <section className="wrap grid items-end gap-10 pt-32 pb-20 lg:grid-cols-12 lg:pt-40 lg:pb-28">
      <motion.div
        className="lg:col-span-6 lg:pb-6"
        initial="hidden"
        animate="show"
        variants={{ show: { transition: { staggerChildren: reduce ? 0 : 0.1 } } }}
      >
        <motion.p variants={item} className="text-xs tracking-[0.2em] text-forest/70 uppercase">
          {t.hero.kicker}
        </motion.p>
        <motion.h1
          variants={item}
          className="mt-6 max-w-3xl font-serif text-[clamp(3rem,6.5vw,6.4rem)] leading-[0.94] tracking-[-0.03em] text-balance text-forest"
        >
          {t.hero.title}
        </motion.h1>
        <motion.p variants={item} className="mt-8 max-w-md text-lg leading-relaxed text-ink/75">
          {t.hero.subtitle}
        </motion.p>
        <motion.div variants={item} className="mt-10 flex flex-wrap gap-3">
          <Link
            href="/#about"
            className="inline-flex min-h-12 items-center rounded-full bg-forest px-6 text-sm text-cream transition-colors hover:bg-ink"
          >
            {t.hero.discover}
          </Link>
          <Link
            href="/#app"
            className="inline-flex min-h-12 items-center rounded-full bg-mint px-6 text-sm text-forest transition-colors hover:bg-paper"
          >
            {t.hero.explore}
          </Link>
        </motion.div>
      </motion.div>

      <div ref={frame} className="lg:col-span-6">
        <div className="relative aspect-[4/5] overflow-hidden rounded-[2rem] bg-mint">
          <motion.div style={{ y }} className="absolute inset-x-0 -top-8 -bottom-8">
            <Image
              src="/photos/hero-dog.jpg"
              alt={t.hero.imageAlt}
              fill
              priority
              sizes="(min-width: 1024px) 46vw, 100vw"
              className="object-cover"
            />
          </motion.div>
        </div>
      </div>
    </section>
  );
}
