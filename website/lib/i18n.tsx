"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useSyncExternalStore,
  type ReactNode,
} from "react";
import az from "@/content/az.json";
import en from "@/content/en.json";
import ru from "@/content/ru.json";
import { isLocale, LOCALE_COOKIE, locales, type Locale } from "@/lib/locale";

export type { Locale };
export { locales };

export type Copy = typeof az;

const copies: Record<Locale, Copy> = {
  az,
  en: en as Copy,
  ru: ru as Copy,
};

const listeners = new Set<() => void>();

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

function readLocale(): Locale {
  const saved = localStorage.getItem(LOCALE_COOKIE);
  return isLocale(saved) ? saved : "az";
}

function getServerLocale(): Locale {
  return "az";
}

function writeLocale(next: Locale) {
  localStorage.setItem(LOCALE_COOKIE, next);
  document.documentElement.lang = next;
  listeners.forEach((listener) => listener());
}

type I18nValue = {
  locale: Locale;
  setLocale: (locale: Locale) => void;
  t: Copy;
};

const I18nContext = createContext<I18nValue | null>(null);

export function I18nProvider({ children }: { children: ReactNode }) {
  const locale = useSyncExternalStore(subscribe, readLocale, getServerLocale);

  useEffect(() => {
    document.documentElement.lang = locale;
  }, [locale]);

  const setLocale = useCallback((next: Locale) => {
    writeLocale(next);
  }, []);

  const value = useMemo(
    () => ({ locale, setLocale, t: copies[locale] }),
    [locale, setLocale],
  );

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}

export function useI18n() {
  const value = useContext(I18nContext);
  if (!value) throw new Error("useI18n must be used within I18nProvider");
  return value;
}

export function useDocumentTitle(title: string) {
  useEffect(() => {
    const apply = () => {
      document.title = title;
    };
    apply();
    // shortcut: Next reapplies the route title after this effect, so set it again once that pass finishes.
    const id = window.setTimeout(apply, 100);
    return () => window.clearTimeout(id);
  }, [title]);
}
