"use client";

import { Footprints, MapPin, Stethoscope, Store } from "lucide-react";
import { Reveal } from "@/components/Reveal";
import { useI18n } from "@/lib/i18n";

const pins = [
  { top: "22%", left: "28%", icon: Footprints },
  { top: "48%", left: "62%", icon: Stethoscope },
  { top: "68%", left: "36%", icon: Store },
];

export function NearMe() {
  const { t } = useI18n();

  return (
    <section className="bg-forest py-24 text-cream lg:py-32" aria-labelledby="near-title">
      <div className="wrap">
        <Reveal>
          <p className="text-xs tracking-[0.2em] text-mint/80 uppercase">{t.near.kicker}</p>
          <div className="mt-5 grid gap-8 lg:grid-cols-12 lg:items-end">
            <h2
              id="near-title"
              className="font-serif text-[clamp(2.6rem,5vw,4.8rem)] leading-[0.98] tracking-[-0.03em] lg:col-span-7"
            >
              {t.near.title}
            </h2>
            <p className="text-base leading-relaxed text-cream/75 lg:col-span-5">{t.near.body}</p>
          </div>
        </Reveal>

        <div className="relative mt-14 overflow-hidden rounded-[2rem] bg-[#102820] lg:min-h-[640px]">
          <svg
            viewBox="0 0 1000 680"
            className="h-72 w-full lg:absolute lg:inset-0 lg:h-full"
            aria-hidden="true"
          >
            <path
              d="M-20 190 C 180 140, 280 280, 500 230 S 820 120, 1040 210"
              fill="none"
              stroke="#DDEBE1"
              strokeWidth="1.4"
              opacity="0.45"
            />
            <path
              d="M140 -20 C 180 160, 90 300, 230 430 S 170 600, 280 740"
              fill="none"
              stroke="#DDEBE1"
              strokeWidth="1.2"
              opacity="0.35"
            />
            <path
              d="M640 -10 C 560 180, 790 250, 710 410 S 880 560, 800 740"
              fill="none"
              stroke="#DDEBE1"
              strokeWidth="1"
              opacity="0.3"
            />
            <circle cx="300" cy="230" r="110" fill="#DDEBE1" opacity="0.06" />
            <circle cx="690" cy="400" r="140" fill="#DDEBE1" opacity="0.05" />
          </svg>

          <div className="pointer-events-none absolute inset-0 hidden lg:block" aria-hidden="true">
            {pins.map((pin) => (
              <span
                key={pin.top}
                className="absolute flex h-11 w-11 -translate-x-1/2 -translate-y-1/2 items-center justify-center rounded-full bg-mint text-forest"
                style={{ top: pin.top, left: pin.left }}
              >
                <MapPin size={14} className="absolute -top-3 text-mint" />
                <pin.icon size={18} />
              </span>
            ))}
          </div>

          <div className="relative grid gap-4 p-4 sm:p-6 lg:absolute lg:inset-0 lg:block lg:p-0">
            {t.near.cards.map((card, index) => (
              <article
                key={card.title}
                className={`rounded-[1.4rem] bg-cream p-5 text-ink lg:absolute lg:w-64 ${
                  index === 0
                    ? "lg:top-10 lg:left-10"
                    : index === 1
                      ? "lg:top-40 lg:right-10"
                      : "lg:bottom-10 lg:left-24"
                }`}
              >
                <p className="font-serif text-2xl text-forest">{card.title}</p>
                <p className="mt-2 text-sm leading-relaxed text-ink/70">{card.text}</p>
              </article>
            ))}
          </div>
        </div>
        <p className="mt-4 text-xs text-cream/55">{t.near.note}</p>
      </div>
    </section>
  );
}
