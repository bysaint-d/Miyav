"use client";

import Link from "next/link";
import { useI18n } from "@/lib/i18n";
import { ANDROID_RELEASE_URL, GITHUB_URL, UNSPLASH_URL } from "@/lib/links";

const explore = [
  { href: "/#features", key: "features" },
  { href: "/#how", key: "how" },
  { href: "/#about", key: "about" },
  { href: "/#download", key: "download" },
] as const;

export function Footer() {
  const { t } = useI18n();

  return (
    <footer className="border-t border-ink/10 bg-cream">
      <div className="wrap grid gap-12 py-16 md:grid-cols-12">
        <div className="md:col-span-5">
          <Link href="/#top" className="font-serif text-3xl text-forest">
            MIYAV
          </Link>
          <p className="mt-4 max-w-sm text-sm leading-relaxed text-ink/70">{t.footer.blurb}</p>
        </div>
        <nav className="md:col-span-3" aria-label={t.footer.explore}>
          <p className="text-xs tracking-[0.16em] text-ink/50 uppercase">{t.footer.explore}</p>
          <ul className="mt-4 space-y-2 text-sm">
            {explore.map((link) => (
              <li key={link.href}>
                <Link href={link.href} className="hover:text-forest">
                  {t.nav[link.key]}
                </Link>
              </li>
            ))}
          </ul>
        </nav>
        <div className="md:col-span-4">
          <p className="text-xs tracking-[0.16em] text-ink/50 uppercase">{t.footer.contact}</p>
          <ul className="mt-4 space-y-2 text-sm">
            <li>
              <a href={GITHUB_URL} className="hover:text-forest" rel="noreferrer">
                {t.footer.github}
              </a>
            </li>
            <li>
              <a href={ANDROID_RELEASE_URL} className="hover:text-forest" rel="noreferrer">
                {t.footer.release}
              </a>
            </li>
            <li>
              <Link href="/privacy" className="hover:text-forest">
                {t.footer.privacy}
              </Link>
            </li>
            <li>
              <Link href="/terms" className="hover:text-forest">
                {t.footer.terms}
              </Link>
            </li>
            <li>
              <Link href="/delete-account" className="hover:text-forest">
                {t.footer.delete}
              </Link>
            </li>
          </ul>
        </div>
      </div>
      <div className="wrap flex flex-col gap-2 border-t border-ink/10 py-6 text-xs text-ink/55 sm:flex-row sm:justify-between">
        <p>{t.footer.rights}</p>
        <a href={UNSPLASH_URL} className="hover:text-forest" rel="noreferrer">
          {t.footer.photos}
        </a>
      </div>
    </footer>
  );
}
