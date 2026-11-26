import type { Metadata } from "next";
import { Manrope, Source_Serif_4 } from "next/font/google";
import { I18nProvider } from "@/lib/i18n";
import "./globals.css";

const sans = Manrope({
  subsets: ["latin", "latin-ext", "cyrillic"],
  variable: "--font-manrope",
  display: "swap",
});

const serif = Source_Serif_4({
  subsets: ["latin", "latin-ext", "cyrillic"],
  variable: "--font-source-serif",
  display: "swap",
});

const description =
  "Azərbaycanda gəzdirmə, sahibləndirmə, yaxın baytar və zoomağaza. Sahiblər və gəzdirənlər üçün Android tətbiqi.";

const siteUrl = process.env.NEXT_PUBLIC_SITE_URL ?? "https://miyav.pages.dev";

export const metadata: Metadata = {
  metadataBase: new URL(siteUrl),
  title: {
    default: "MIYAV — heyvanın daha yaxşı dünyası",
    template: "%s — MIYAV",
  },
  description,
  applicationName: "MIYAV",
  openGraph: {
    title: "MIYAV — heyvanın daha yaxşı dünyası",
    description,
    locale: "az_AZ",
    type: "website",
    siteName: "MIYAV",
  },
  twitter: {
    card: "summary_large_image",
    title: "MIYAV",
    description,
  },
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="az" className={`${sans.variable} ${serif.variable} h-full antialiased`}>
      <body className="min-h-full bg-cream font-sans text-ink">
        <I18nProvider>{children}</I18nProvider>
      </body>
    </html>
  );
}
