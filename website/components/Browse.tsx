"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { useDocumentTitle, useI18n } from "@/lib/i18n";
import {
  myListings,
  places,
  publicConfig,
  publishedListings,
  signIn,
  type ListingRow,
  type PlaceRow,
  type Session,
} from "@/lib/catalog";
import { saveSession } from "@/lib/session";

const kinds = ["vet", "shop", "grooming", "hotel", "hospital", "pharmacy", "training", "transport"] as const;
const placeKind: Record<(typeof kinds)[number], string> = {
  vet: "vet",
  shop: "pet_shop",
  grooming: "grooming",
  hotel: "hotel",
  hospital: "hospital",
  pharmacy: "pharmacy",
  training: "training",
  transport: "transport",
};

export function Browse() {
  const { t } = useI18n();
  const copy = t.browse;
  const studio = t.studio;
  useDocumentTitle(copy.title);
  const config = publicConfig();
  const url = config?.url ?? "";
  const key = config?.key ?? "";
  const [section, setSection] = useState<"adoption" | (typeof kinds)[number]>("adoption");
  const [query, setQuery] = useState("");
  const [listings, setListings] = useState<ListingRow[]>([]);
  const [placeRows, setPlaceRows] = useState<PlaceRow[]>([]);
  const [mine, setMine] = useState<ListingRow[]>([]);
  const [selected, setSelected] = useState<string>("");
  const [state, setState] = useState<"ready" | "loading" | "error">("loading");
  const [session, setSession] = useState<Session | null>(null);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [authError, setAuthError] = useState("");

  useEffect(() => {
    if (!url || !key) {
      setState("ready");
      return;
    }
    const current = { url, key };
    let cancelled = false;
    setState("loading");
    const load =
      section === "adoption"
        ? publishedListings(current).then((rows) => {
            if (!cancelled) setListings(rows);
          })
        : places(current, placeKind[section]).then((rows) => {
            if (!cancelled) setPlaceRows(rows);
          });
    load
      .then(() => {
        if (!cancelled) setState("ready");
      })
      .catch(() => {
        if (!cancelled) setState("error");
      });
    return () => {
      cancelled = true;
    };
  }, [section, url, key]);

  useEffect(() => {
    if (!url || !key || !session) return;
    myListings({ url, key }, session).then(setMine).catch(() => setMine([]));
  }, [url, key, session]);

  const needle = query.trim().toLowerCase();
  const shownListings = listings.filter((row) =>
    `${row.name} ${row.breed ?? ""} ${row.city} ${row.description}`.toLowerCase().includes(needle),
  );
  const shownPlaces = placeRows.filter((row) =>
    `${row.name} ${row.address ?? ""}`.toLowerCase().includes(needle),
  );
  const current =
    section === "adoption"
      ? shownListings.find((row) => row.id === selected)
      : shownPlaces.find((row) => row.id === selected);

  return (
    <div className="min-h-screen bg-cream text-ink">
      <header className="border-b border-ink/10">
        <div className="wrap flex h-16 items-center justify-between">
          <Link href="/" className="font-serif text-2xl text-forest">
            MIYAV
          </Link>
          <Link href="/account" className="text-sm text-forest">
            {t.account.profile}
          </Link>
        </div>
      </header>
      <main className="wrap grid gap-8 py-8 lg:grid-cols-[16rem_1fr_20rem]">
        <div className="space-y-3">
          <button type="button" className={chip(section === "adoption")} onClick={() => setSection("adoption")}>
            {copy.adoption}
          </button>
          {kinds.map((kind) => (
            <button key={kind} type="button" className={chip(section === kind)} onClick={() => setSection(kind)}>
              {studio[kind]}
            </button>
          ))}
          <form
            className="space-y-2 rounded-3xl bg-paper p-4"
            onSubmit={async (event) => {
              event.preventDefault();
              if (!url || !key) return;
              setAuthError("");
              try {
                const next = await signIn({ url, key }, email, password);
                saveSession(next);
                setSession(next);
                setPassword("");
              } catch {
                setAuthError(copy.error);
              }
            }}
          >
            <p className="text-sm font-medium">{copy.signedIn}</p>
            {session ? (
              <>
                <p className="text-sm text-ink/70">{session.email}</p>
                <button type="button" className="text-sm text-forest" onClick={() => setSession(null)}>
                  {copy.signOut}
                </button>
              </>
            ) : (
              <>
                <input className="w-full rounded-2xl bg-cream p-2 text-sm" placeholder={copy.email} value={email} onChange={(event) => setEmail(event.target.value)} />
                <input className="w-full rounded-2xl bg-cream p-2 text-sm" placeholder={copy.password} type="password" value={password} onChange={(event) => setPassword(event.target.value)} />
                <button type="submit" className="rounded-full bg-forest px-4 py-2 text-sm text-cream" disabled={!url}>
                  {copy.signIn}
                </button>
                {authError && <p className="text-xs text-ink/70">{authError}</p>}
              </>
            )}
          </form>
        </div>
        <section>
          <h1 className="font-serif text-4xl text-forest">{copy.title}</h1>
          <input
            className="mt-4 w-full rounded-full bg-paper px-4 py-3"
            placeholder={copy.search}
            value={query}
            onChange={(event) => setQuery(event.target.value)}
          />
          {!url && <p className="mt-6 rounded-3xl bg-paper p-6">{copy.missing}</p>}
          {url && state === "loading" && <p className="mt-6">{copy.loading}</p>}
          {url && state === "error" && <p className="mt-6">{copy.error}</p>}
          {url && state === "ready" && section === "adoption" && shownListings.length === 0 && (
            <p className="mt-6 rounded-3xl bg-paper p-6">{copy.empty}</p>
          )}
          {url && state === "ready" && section !== "adoption" && shownPlaces.length === 0 && (
            <p className="mt-6 rounded-3xl bg-paper p-6">{copy.empty}</p>
          )}
          <ul className="mt-6 space-y-3">
            {section === "adoption"
              ? shownListings.map((row) => (
                  <li key={row.id}>
                    <button type="button" className="w-full rounded-3xl bg-paper p-4 text-left" onClick={() => setSelected(row.id)}>
                      <span className="font-medium">{row.name}</span>
                      <span className="mt-1 block text-sm text-ink/60">
                        {row.species} · {row.city}
                      </span>
                    </button>
                  </li>
                ))
              : shownPlaces.map((row) => (
                  <li key={row.id}>
                    <button type="button" className="w-full rounded-3xl bg-paper p-4 text-left" onClick={() => setSelected(row.id)}>
                      <span className="font-medium">{row.name}</span>
                      <span className="mt-1 block text-sm text-ink/60">{row.address ?? row.kind}</span>
                    </button>
                  </li>
                ))}
          </ul>
        </section>
        <aside className="space-y-4">
          <div className="rounded-3xl bg-paper p-5">
            <h2 className="font-serif text-2xl text-forest">{copy.detail}</h2>
            {!current && <p className="mt-3 text-sm text-ink/60">{copy.empty}</p>}
            {current && "description" in current && (
              <div className="mt-3 text-sm leading-relaxed">
                <p className="font-medium">{current.name}</p>
                <p className="mt-2 text-ink/70">{current.description}</p>
                <p className="mt-2 text-ink/50">{current.status}</p>
              </div>
            )}
            {current && "verified" in current && (
              <div className="mt-3 text-sm">
                <p className="font-medium">{current.name}</p>
                <p className="mt-2 text-ink/70">{current.address}</p>
                <p className="mt-1 text-ink/70">{current.phone}</p>
              </div>
            )}
          </div>
          {session && (
            <div className="rounded-3xl bg-paper p-5">
              <h2 className="font-serif text-2xl text-forest">{copy.mine}</h2>
              <ul className="mt-3 space-y-2 text-sm">
                {mine.map((row) => (
                  <li key={row.id}>
                    {row.name} · {row.status}
                  </li>
                ))}
                {mine.length === 0 && <li className="text-ink/60">{copy.empty}</li>}
              </ul>
            </div>
          )}
        </aside>
      </main>
    </div>
  );
}

function chip(active: boolean) {
  return `block w-full rounded-full px-4 py-2 text-left text-sm ${active ? "bg-forest text-cream" : "bg-paper text-ink"}`;
}
