"use client";

import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import { Menu, X } from "lucide-react";
import Link from "next/link";
import { useEffect, useState } from "react";
import { locales, useI18n, type Locale } from "@/lib/i18n";
import { androidDownloadUrl } from "@/lib/links";

const links = [
  { href: "/browse", key: "app" },
  { href: "/#features", key: "features" },
  { href: "/#how", key: "how" },
  { href: "/#about", key: "about" },
] as const;

export function Header() {
  const { t, locale, setLocale } = useI18n();
  const reduce = useReducedMotion();
  const [open, setOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 8);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  useEffect(() => {
    document.body.style.overflow = open ? "hidden" : "";
    return () => {
      document.body.style.overflow = "";
    };
  }, [open]);

  const close = () => setOpen(false);

  return (
    <header
      className={`fixed inset-x-0 top-0 z-50 transition-colors duration-300 ${
        scrolled || open
          ? "border-b border-ink/10 bg-cream/90 backdrop-blur-md"
          : "bg-cream/40 backdrop-blur-[2px]"
      }`}
    >
      <div className="wrap flex h-[4.5rem] items-center justify-between gap-4">
        <Link href="/#top" className="font-serif text-2xl tracking-tight text-forest">
          MIYAV
        </Link>

        <nav className="hidden items-center gap-8 text-sm md:flex" aria-label={t.nav.features}>
          {links.map((link) => (
            <Link
              key={link.href}
              href={link.href}
              className="text-ink/80 transition-colors hover:text-forest"
            >
              {t.nav[link.key]}
            </Link>
          ))}
        </nav>

        <div className="flex items-center gap-2 sm:gap-3">
          <LanguageSwitcher locale={locale} setLocale={setLocale} label={t.nav.language} />
          <a
            href={androidDownloadUrl()}
            className="hidden rounded-full bg-forest px-4 py-2 text-sm text-cream transition-colors hover:bg-ink sm:inline-flex"
          >
            {t.nav.download}
          </a>
          <button
            type="button"
            className="inline-flex h-11 w-11 items-center justify-center rounded-full text-forest md:hidden"
            aria-expanded={open}
            aria-label={open ? t.nav.close : t.nav.open}
            onClick={() => setOpen((value) => !value)}
          >
            {open ? <X size={22} /> : <Menu size={22} />}
          </button>
        </div>
      </div>

      <AnimatePresence>
        {open ? (
          <motion.nav
            initial={reduce ? false : { opacity: 0, y: -8 }}
            animate={{ opacity: 1, y: 0 }}
            exit={reduce ? undefined : { opacity: 0, y: -8 }}
            transition={{ duration: 0.25 }}
            className="border-t border-ink/10 bg-cream px-6 py-6 md:hidden"
            aria-label={t.nav.open}
          >
            <ul className="flex flex-col gap-1">
              {links.map((link) => (
                <li key={link.href}>
                  <Link
                    href={link.href}
                    onClick={close}
                    className="block rounded-2xl px-3 py-3 font-serif text-3xl text-forest"
                  >
                    {t.nav[link.key]}
                  </Link>
                </li>
              ))}
              <li>
                <a
                  href={androidDownloadUrl()}
                  className="mt-3 inline-flex rounded-full bg-forest px-5 py-3 text-sm text-cream"
                >
                  {t.nav.download}
                </a>
              </li>
            </ul>
          </motion.nav>
        ) : null}
      </AnimatePresence>
    </header>
  );
}

function LanguageSwitcher({
  locale,
  setLocale,
  label,
}: {
  locale: Locale;
  setLocale: (locale: Locale) => void;
  label: string;
}) {
  return (
    <div role="group" aria-label={label} className="flex rounded-full bg-mint/70 p-1">
      {locales.map((item) => (
        <button
          key={item}
          type="button"
          aria-pressed={locale === item}
          onClick={() => setLocale(item)}
          className={`min-h-9 min-w-9 rounded-full px-2 text-xs tracking-wide transition-colors ${
            locale === item ? "bg-forest text-cream" : "text-forest hover:bg-paper"
          }`}
        >
          {item.toUpperCase()}
        </button>
      ))}
    </div>
  );
}
