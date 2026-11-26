import type { Metadata } from "next";
import { LegalPage } from "@/components/LegalPage";

export const metadata: Metadata = {
  title: "Hesabı silmək",
  description: "MIYAV hesabını tətbiqdə və ya tətbiq olmadan silmək.",
};

export default function DeleteAccountPage() {
  return <LegalPage page="deleteAccount" />;
}
