"use client";

import Link from "next/link";
import { useMemo, useState } from "react";
import { useDocumentTitle, useI18n } from "@/lib/i18n";
import {
  HEALTH_DISCLAIMER,
  TEST_PAYMENT,
  exampleSchedule,
  quote,
  validateMating,
  type MatingDraft,
} from "@/lib/marketplace";

type Tab = "home" | "near" | "services" | "messages" | "profile";

const categories = [
  "vet",
  "shop",
  "grooming",
  "hotel",
  "hospital",
  "pharmacy",
  "training",
  "transport",
] as const;

export function AppShell() {
  const { t, locale, setLocale } = useI18n();
  const copy = t.studio;
  useDocumentTitle(copy.title);
  const [tab, setTab] = useState<Tab>("home");
  const [dark, setDark] = useState(false);
  const [category, setCategory] = useState<(typeof categories)[number]>("vet");
  const [price, setPrice] = useState("30");
  const [notice, setNotice] = useState("");
  const [draft, setDraft] = useState<MatingDraft>({
    name: "",
    breed: "",
    ageMonths: 24,
    weightKg: 18,
    description: "",
    healthNotes: "",
    photoName: "",
  });

  const breakdown = useMemo(() => {
    const amount = Number(price);
    if (!Number.isFinite(amount)) return null;
    return quote(amount, exampleSchedule(1000), "walking");
  }, [price]);

  const tabs: { id: Tab; label: string }[] = [
    { id: "home", label: copy.home },
    { id: "near", label: copy.near },
    { id: "services", label: copy.services },
    { id: "messages", label: copy.messages },
    { id: "profile", label: copy.profile },
  ];

  function publish() {
    if (!validateMating(draft)) {
      setNotice(copy.invalid);
      return;
    }
    const saved = JSON.parse(localStorage.getItem("miyav-mating") ?? "[]") as MatingDraft[];
    saved.unshift(draft);
    localStorage.setItem("miyav-mating", JSON.stringify(saved.slice(0, 20)));
    setNotice(copy.saved);
  }

  return (
    <div data-theme={dark ? "dark" : "light"} className="app-shell min-h-screen">
      <header className="border-b border-ink/10">
        <div className="wrap flex h-16 items-center justify-between">
          <Link href="/" className="font-serif text-2xl text-forest">
            {copy.title}
          </Link>
          <div className="flex items-center gap-3 text-sm">
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={dark} onChange={(event) => setDark(event.target.checked)} />
              {copy.theme}
            </label>
            <select
              aria-label={t.nav.language}
              value={locale}
              onChange={(event) => setLocale(event.target.value as "az" | "en" | "ru")}
              className="rounded-full bg-paper px-3 py-1"
            >
              <option value="az">AZ</option>
              <option value="en">EN</option>
              <option value="ru">RU</option>
            </select>
          </div>
        </div>
      </header>

      <main className="wrap grid gap-8 py-8 lg:grid-cols-[16rem_1fr]">
        <nav className="flex gap-2 overflow-auto lg:flex-col" aria-label={copy.title}>
          {tabs.map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => setTab(item.id)}
              className={`rounded-full px-4 py-2 text-left text-sm ${
                tab === item.id ? "bg-forest text-cream" : "bg-paper text-ink"
              }`}
            >
              {item.label}
            </button>
          ))}
        </nav>

        <section className="rounded-[1.75rem] bg-paper p-6 shadow-sm">
          {tab === "home" && (
            <div>
              <h1 className="font-serif text-4xl text-forest">{copy.home}</h1>
              <p className="mt-4 max-w-xl text-ink/75">{copy.homeLead}</p>
              <div className="mt-8 grid gap-4 sm:grid-cols-2">
                {(["near", "services", "messages", "profile"] as Tab[]).map((id) => (
                  <button
                    key={id}
                    type="button"
                    onClick={() => setTab(id)}
                    className="rounded-3xl bg-mint p-5 text-left font-serif text-2xl text-forest"
                  >
                    {copy[id]}
                  </button>
                ))}
              </div>
            </div>
          )}

          {(tab === "near" || tab === "services") && (
            <div>
              <h1 className="font-serif text-4xl text-forest">{tab === "near" ? copy.near : copy.services}</h1>
              <p className="mt-4 text-ink/75">{copy.servicesLead}</p>
              <div className="mt-6 flex flex-wrap gap-2">
                {categories.map((item) => (
                  <button
                    key={item}
                    type="button"
                    onClick={() => setCategory(item)}
                    className={`rounded-full px-3 py-1 text-sm ${
                      category === item ? "bg-forest text-cream" : "bg-mint text-forest"
                    }`}
                  >
                    {copy[item]}
                  </button>
                ))}
              </div>
              <p className="mt-8 rounded-3xl bg-cream p-6 text-ink/70">{copy.emptyPlaces}</p>
            </div>
          )}

          {tab === "messages" && (
            <div>
              <h1 className="font-serif text-4xl text-forest">{copy.messages}</h1>
              <p className="mt-4 text-ink/75">{copy.messagesEmpty}</p>
            </div>
          )}

          {tab === "profile" && (
            <div className="grid gap-8">
              <div>
                <h1 className="font-serif text-4xl text-forest">{copy.matingTitle}</h1>
                <p className="mt-3 max-w-xl text-sm text-ink/70">{copy.matingBody}</p>
                <p className="mt-2 max-w-xl text-xs text-ink/50">{HEALTH_DISCLAIMER}</p>
                <form
                  className="mt-6 grid gap-3 sm:grid-cols-2"
                  onSubmit={(event) => {
                    event.preventDefault();
                    publish();
                  }}
                >
                  <Field label={copy.name} value={draft.name} onChange={(name) => setDraft({ ...draft, name })} />
                  <Field label={copy.breed} value={draft.breed} onChange={(breed) => setDraft({ ...draft, breed })} />
                  <Field
                    label={copy.age}
                    value={String(draft.ageMonths)}
                    onChange={(value) => setDraft({ ...draft, ageMonths: Number(value) })}
                  />
                  <Field
                    label={copy.weight}
                    value={String(draft.weightKg)}
                    onChange={(value) => setDraft({ ...draft, weightKg: Number(value) })}
                  />
                  <label className="sm:col-span-2 text-sm">
                    {copy.description}
                    <textarea
                      className="mt-1 w-full rounded-2xl border border-ink/10 bg-cream p-3"
                      value={draft.description}
                      onChange={(event) => setDraft({ ...draft, description: event.target.value })}
                    />
                  </label>
                  <label className="sm:col-span-2 text-sm">
                    {copy.health}
                    <input
                      className="mt-1 w-full rounded-2xl border border-ink/10 bg-cream p-3"
                      value={draft.healthNotes}
                      onChange={(event) => setDraft({ ...draft, healthNotes: event.target.value })}
                    />
                  </label>
                  <label className="text-sm">
                    {copy.photo}
                    <input
                      type="file"
                      accept="image/*"
                      className="mt-1 block w-full text-sm"
                      onChange={(event) =>
                        setDraft({ ...draft, photoName: event.target.files?.[0]?.name ?? "" })
                      }
                    />
                  </label>
                  <button type="submit" className="rounded-full bg-forest px-5 py-3 text-cream sm:self-end">
                    {copy.publish}
                  </button>
                </form>
                {notice && <p className="mt-4 text-sm text-forest">{notice}</p>}
              </div>

              <div>
                <h2 className="font-serif text-3xl text-forest">{copy.quoteTitle}</h2>
                <label className="mt-4 block text-sm">
                  {copy.price}
                  <input
                    className="mt-1 w-full max-w-xs rounded-2xl border border-ink/10 bg-cream p-3"
                    value={price}
                    onChange={(event) => setPrice(event.target.value)}
                  />
                </label>
                {breakdown && (
                  <p className="mt-4 text-ink">
                    {breakdown.price} {breakdown.currency} → {copy.platform} {breakdown.platformAmount} / {copy.provider}{" "}
                    {breakdown.providerAmount}
                  </p>
                )}
                <p className="mt-2 text-xs text-ink/60">
                  {copy.testNote} {TEST_PAYMENT.environment}
                </p>
              </div>
            </div>
          )}
        </section>
      </main>
    </div>
  );
}

function Field({ label, value, onChange }: { label: string; value: string; onChange: (value: string) => void }) {
  return (
    <label className="text-sm">
      {label}
      <input
        className="mt-1 w-full rounded-2xl border border-ink/10 bg-cream p-3"
        value={value}
        onChange={(event) => onChange(event.target.value)}
      />
    </label>
  );
}
