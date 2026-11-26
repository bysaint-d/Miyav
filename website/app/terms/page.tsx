import type { Metadata } from "next";
import { LegalPage } from "@/components/LegalPage";

export const metadata: Metadata = {
  title: "Şərtlər",
  description: "MIYAV gəzdirmə, sahibləndirmə və ödəniş şərtləri.",
};

export default function TermsPage() {
  return <LegalPage page="terms" />;
}
