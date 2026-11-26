export const locales = ["az", "en", "ru"] as const;

export type Locale = (typeof locales)[number];

export const LOCALE_COOKIE = "miyav-locale";

export function isLocale(value: string | undefined | null): value is Locale {
  return value === "az" || value === "en" || value === "ru";
}
