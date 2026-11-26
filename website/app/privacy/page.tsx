import type { Metadata } from "next";
import { LegalPage } from "@/components/LegalPage";

export const metadata: Metadata = {
  title: "Məxfilik",
  description:
    "MIYAV hesabı, elan yeri və gəzinti zamanı dəqiq yerin kimə göründüyü.",
};

export default function PrivacyPage() {
  return <LegalPage page="privacy" />;
}
