"use client";

import Link from "next/link";
import { useEffect, useState, type ReactNode } from "react";
import { useI18n } from "@/lib/i18n";
import { myListings, publicConfig, type ListingRow } from "@/lib/catalog";
import {
  createListing,
  deletePet,
  deleteStorage,
  favoriteIds,
  messages,
  notifications,
  patchListing,
  pets,
  profile,
  savePet,
  saveProfile,
  sendMessage,
  services,
  transitionBooking,
  uploadListingPhoto,
  uploadPetPhoto,
  wallet,
  withdrawals,
  createBooking,
  bookings,
  conversations,
  type BookingRow,
  type Conversation,
  type Notice,
  type PetRow,
  type ServiceRow,
} from "@/lib/accountApi";
import { clearSession, loadSession, recover, register, saveSession, type AuthResult } from "@/lib/session";
import { watchTable } from "@/lib/realtime";
import { signIn } from "@/lib/catalog";

const links = [
  ["", "profile"],
  ["listings", "listings"],
  ["pets", "pets"],
  ["favorites", "favorites"],
  ["bookings", "bookings"],
  ["messages", "messages"],
  ["notifications", "notifications"],
  ["wallet", "wallet"],
] as const;

export function AccountView({ section }: { section: (typeof links)[number][0] | "reset" }) {
  const { t } = useI18n();
  const copy = t.account;
  const config = publicConfig();
  const [session, setSession] = useState(loadSession());
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");
  const [busy, setBusy] = useState(false);
  const [badges, setBadges] = useState({ notes: 0, chats: 0 });
  const url = config?.url ?? "";
  const key = config?.key ?? "";

  useEffect(() => setSession(loadSession()), []);

  useEffect(() => {
    if (!url || !key || !session) return;
    const current = { url, key };
    let closed = false;
    const refreshBadges = () => {
      notifications(current, session)
        .then((rows) => {
          if (!closed) setBadges((previous) => ({ ...previous, notes: rows.filter((row) => !row.read_at).length }));
        })
        .catch(() => undefined);
      conversations(current, session)
        .then((rows) => {
          if (!closed) setBadges((previous) => ({ ...previous, chats: rows.filter((row) => row.unread).length }));
        })
        .catch(() => undefined);
    };
    const bump = () => {
      refreshBadges();
      window.dispatchEvent(new Event("miyav-sync"));
    };
    refreshBadges();
    const stops = [
      watchTable(current, session.accessToken, "notifications", `user_id=eq.${session.userId}`, bump),
      watchTable(current, session.accessToken, "messages", "", bump),
      watchTable(current, session.accessToken, "bookings", "", bump),
      watchTable(current, session.accessToken, "adoption_listings", "", bump),
    ];
    return () => {
      closed = true;
      stops.forEach((stop) => stop());
    };
  }, [url, key, session]);

  async function run(work: () => Promise<void>) {
    setError("");
    setInfo("");
    setBusy(true);
    try {
      await work();
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : copy.error);
    } finally {
      setBusy(false);
    }
  }

  if (!config) return <Shell copy={copy}><p>{t.browse.missing}</p></Shell>;
  if (!session && section !== "reset") {
    return (
      <Shell copy={copy}>
        <AuthPanel
          copy={copy}
          busy={busy}
          error={error}
          info={info}
          onRegister={(email, password, name) =>
            run(async () => {
              const result: AuthResult = await register(config, email, password, name);
              if (result.needsConfirmation) setInfo(copy.confirmEmail);
              else if (result.session) setSession(result.session);
            })
          }
          onSignIn={(email, password) =>
            run(async () => {
              const next = await signIn(config, email, password);
              saveSession(next);
              setSession(next);
            })
          }
          onRecover={(email) => run(async () => { await recover(config, email); setInfo(copy.recoverSent); })}
        />
      </Shell>
    );
  }

  return (
    <Shell copy={copy} signedIn={session?.email} badges={badges} onSignOut={() => { clearSession(); setSession(null); }}>
      {busy && <p>{copy.loading}</p>}
      {error && <p className="text-sm">{error}</p>}
      {info && <p className="text-sm">{info}</p>}
      {session && section === "" && <ProfileForm config={config} session={session} copy={copy} run={run} />}
      {session && section === "listings" && <Listings config={config} session={session} copy={copy} run={run} />}
      {session && section === "pets" && <Pets config={config} session={session} copy={copy} run={run} />}
      {session && section === "favorites" && <Favorites config={config} session={session} copy={copy} />}
      {session && section === "bookings" && <Bookings config={config} session={session} copy={copy} run={run} />}
      {session && section === "messages" && <Messages config={config} session={session} copy={copy} run={run} />}
      {session && section === "notifications" && <Notifications config={config} session={session} copy={copy} />}
      {session && section === "wallet" && <Wallet config={config} session={session} copy={copy} />}
      {section === "reset" && <Reset copy={copy} config={config} run={run} />}
    </Shell>
  );
}

function Shell({
  copy,
  children,
  signedIn,
  badges,
  onSignOut,
}: {
  copy: AccountCopy;
  children: ReactNode;
  signedIn?: string;
  badges?: { notes: number; chats: number };
  onSignOut?: () => void;
}) {
  return (
    <div className="min-h-screen bg-cream text-ink">
      <div className="wrap flex gap-8 py-8">
        <nav className="hidden w-48 shrink-0 space-y-2 md:block">
          {links.map(([href, label]) => (
            <Link key={label} href={href ? `/account/${href}` : "/account"} className="block rounded-full bg-paper px-4 py-2 text-sm">
              {copy[label]}
              {label === "notifications" && badges && badges.notes > 0 ? ` (${badges.notes})` : ""}
              {label === "messages" && badges && badges.chats > 0 ? ` (${badges.chats})` : ""}
            </Link>
          ))}
          {signedIn && (
            <button type="button" className="text-sm text-forest" onClick={onSignOut}>
              {copy.signOut} · {signedIn}
            </button>
          )}
        </nav>
        <div className="min-w-0 flex-1">{children}</div>
      </div>
    </div>
  );
}

type AccountCopy = {
  profile: string;
  listings: string;
  pets: string;
  favorites: string;
  bookings: string;
  messages: string;
  notifications: string;
  wallet: string;
  signOut: string;
  loading: string;
  error: string;
  confirmEmail: string;
  recoverSent: string;
  register: string;
  signIn: string;
  recover: string;
  name: string;
  save: string;
  saved: string;
  archive: string;
  publish: string;
  draft: string;
  send: string;
  password: string;
  reset: string;
  statusDraft: string;
  statusActive: string;
  statusAdopted: string;
  statusDeleted: string;
};

function AuthPanel({
  copy,
  busy,
  error,
  info,
  onRegister,
  onSignIn,
  onRecover,
}: {
  copy: AccountCopy;
  busy: boolean;
  error: string;
  info: string;
  onRegister: (email: string, password: string, name: string) => void;
  onSignIn: (email: string, password: string) => void;
  onRecover: (email: string) => void;
}) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [name, setName] = useState("");
  const valid = email.includes("@") && password.length >= 8 && name.trim().length >= 2;
  return (
    <form className="max-w-md space-y-3 rounded-3xl bg-paper p-6" onSubmit={(event) => event.preventDefault()}>
      <input className="w-full rounded-2xl bg-cream p-3" placeholder={copy.name} value={name} onChange={(event) => setName(event.target.value)} />
      <input className="w-full rounded-2xl bg-cream p-3" placeholder="email" value={email} onChange={(event) => setEmail(event.target.value)} />
      <input className="w-full rounded-2xl bg-cream p-3" placeholder={copy.password} type="password" value={password} onChange={(event) => setPassword(event.target.value)} />
      <div className="flex flex-wrap gap-2">
        <button type="button" disabled={busy || !valid} className="rounded-full bg-forest px-4 py-2 text-sm text-cream" onClick={() => onRegister(email, password, name)}>{copy.register}</button>
        <button type="button" disabled={busy || !email.includes("@") || password.length < 8} className="rounded-full bg-paper px-4 py-2 text-sm ring-1 ring-ink/10" onClick={() => onSignIn(email, password)}>{copy.signIn}</button>
        <button type="button" disabled={busy || !email.includes("@")} className="text-sm text-forest" onClick={() => onRecover(email)}>{copy.recover}</button>
      </div>
      {error && <p className="text-sm">{error}</p>}
      {info && <p className="text-sm">{info}</p>}
    </form>
  );
}

function ProfileForm({ config, session, copy, run }: PanelProps) {
  const [name, setName] = useState("");
  const [city, setCity] = useState("");
  const [bio, setBio] = useState("");
  useEffect(() => {
    profile(config, session).then((row) => {
      if (!row) return;
      setName(row.full_name ?? "");
      setCity(row.city ?? "");
      setBio(row.bio ?? "");
    }).catch(() => undefined);
  }, [config, session]);
  return (
    <form className="max-w-lg space-y-3" onSubmit={(event) => { event.preventDefault(); run(async () => { await saveProfile(config, session, { full_name: name, city, bio }); }); }}>
      <input className="w-full rounded-2xl bg-paper p-3" value={name} onChange={(event) => setName(event.target.value)} />
      <input className="w-full rounded-2xl bg-paper p-3" value={city} onChange={(event) => setCity(event.target.value)} />
      <textarea className="w-full rounded-2xl bg-paper p-3" value={bio} onChange={(event) => setBio(event.target.value)} />
      <button className="rounded-full bg-forest px-4 py-2 text-sm text-cream" type="submit">{copy.save}</button>
    </form>
  );
}

function Listings({ config, session, copy, run }: PanelProps) {
  const [rows, setRows] = useState<ListingRow[]>([]);
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [city, setCity] = useState("Bakı");
  const [files, setFiles] = useState<File[]>([]);
  const reload = () => myListings(config, session).then(setRows);
  useEffect(() => {
    reload().catch(() => setRows([]));
    const onSync = () => { reload().catch(() => undefined); };
    window.addEventListener("miyav-sync", onSync);
    return () => window.removeEventListener("miyav-sync", onSync);
  }, [config, session]);
  return (
    <div className="space-y-4">
      <form className="space-y-2 rounded-3xl bg-paper p-4" onSubmit={(event) => {
        event.preventDefault();
        run(async () => {
          const id = crypto.randomUUID();
          const photos: string[] = [];
          try {
            for (const file of files.slice(0, 5)) photos.push(await uploadListingPhoto(config, session, id, file));
            await createListing(config, session, {
              id, name, species: "dog", breed: "", age_months: 12, gender: "unknown", city,
              description, status: photos.length ? "active" : "draft", vaccination: "unknown", photos, location_name: "",
            });
          } catch (error) {
            await Promise.all(photos.map((path) => deleteStorage(config, session, "adoptions", path).catch(() => undefined)));
            throw error;
          }
          setFiles([]);
          await reload();
        });
      }}>
        <input className="w-full rounded-2xl bg-cream p-3" value={name} onChange={(event) => setName(event.target.value)} required minLength={1} />
        <textarea className="w-full rounded-2xl bg-cream p-3" value={description} minLength={10} onChange={(event) => setDescription(event.target.value)} required />
        <input className="w-full rounded-2xl bg-cream p-3" value={city} onChange={(event) => setCity(event.target.value)} />
        <input type="file" accept="image/jpeg,image/png,image/webp" multiple onChange={(event) => setFiles([...(event.target.files ?? [])])} />
        <button className="rounded-full bg-forest px-4 py-2 text-sm text-cream" type="submit">{copy.publish}</button>
        <p className="text-xs text-ink/60">{copy.draft}</p>
      </form>
      <ul className="space-y-2">
        {rows.map((row) => (
          <ListingEditor key={row.id} row={row} config={config} session={session} copy={copy} run={run} reload={reload} />
        ))}
      </ul>
    </div>
  );
}

function statusText(copy: AccountCopy, status: string) {
  if (status === "draft") return copy.statusDraft;
  if (status === "active") return copy.statusActive;
  if (status === "adopted") return copy.statusAdopted;
  if (status === "deleted") return copy.statusDeleted;
  return status;
}

function ListingEditor({ row, config, session, copy, run, reload }: PanelProps & { row: ListingRow; reload: () => Promise<unknown> }) {
  const photos = row.photos ?? [];
  async function save(next: string[]) {
    await patchListing(config, session, row.id, { photos: next, status: next.length ? row.status === "draft" ? "draft" : row.status : "draft" });
    await reload();
  }
  return (
    <li className="space-y-2 rounded-3xl bg-paper p-4 text-sm">
      <div className="flex items-center justify-between">
        <span>{row.name} · {statusText(copy, row.status)}</span>
        {row.status !== "deleted" && (
          <button type="button" onClick={() => run(async () => { await patchListing(config, session, row.id, { status: "deleted" }); await reload(); })}>{copy.archive}</button>
        )}
      </div>
      <div className="flex flex-wrap gap-2">
        {photos.map((path, index) => (
          <div key={path} className="w-24">
            <AuthImage config={config} session={session} path={path} />
            <div className="mt-1 flex gap-1">
              <button type="button" disabled={index === 0} onClick={() => run(async () => { const next = [...photos]; const [item] = next.splice(index, 1); next.unshift(item); await save(next); })}>1</button>
              <button type="button" disabled={index === 0} onClick={() => run(async () => { const next = [...photos]; [next[index - 1], next[index]] = [next[index], next[index - 1]]; await save(next); })}>↑</button>
              <button type="button" onClick={() => run(async () => { await deleteStorage(config, session, "adoptions", path); await save(photos.filter((item) => item !== path)); })}>×</button>
            </div>
          </div>
        ))}
      </div>
      <input type="file" accept="image/jpeg,image/png,image/webp" onChange={(event) => {
        const file = event.target.files?.[0];
        if (!file || photos.length >= 5) return;
        run(async () => {
          const path = await uploadListingPhoto(config, session, row.id, file);
          try {
            await save([...photos, path]);
          } catch (error) {
            await deleteStorage(config, session, "adoptions", path).catch(() => undefined);
            throw error;
          }
        });
      }} />
    </li>
  );
}

function AuthImage({ config, session, path }: { config: PanelProps["config"]; session: PanelProps["session"]; path: string }) {
  const [src, setSrc] = useState("");
  useEffect(() => {
    let url = "";
    let cancelled = false;
    fetch(`${config.url}/storage/v1/object/authenticated/adoptions/${path}`, {
      headers: { apikey: config.key, Authorization: `Bearer ${session.accessToken}` },
    })
      .then((response) => (response.ok ? response.blob() : Promise.reject()))
      .then((blob) => {
        if (cancelled) return;
        url = URL.createObjectURL(blob);
        setSrc(url);
      })
      .catch(() => undefined);
    return () => {
      cancelled = true;
      if (url) URL.revokeObjectURL(url);
    };
  }, [config, session, path]);
  return src ? <img src={src} alt="" className="h-24 w-24 rounded-2xl object-cover" /> : <div className="h-24 w-24 rounded-2xl bg-cream" />;
}

function Favorites({ config, session, copy }: Omit<PanelProps, "run">) {
  const [rows, setRows] = useState<ListingRow[]>([]);
  useEffect(() => {
    favoriteIds(config, session).then(async (ids) => {
      if (!ids.length) { setRows([]); return; }
      const mine = await myListings(config, session).catch(() => [] as ListingRow[]);
      const published = await fetch(`${config.url}/rest/v1/adoption_listings?select=id,name,species,breed,city,description,status&id=in.(${ids.join(",")})`, {
        headers: { apikey: config.key, Authorization: `Bearer ${config.key}` },
      }).then((response) => response.ok ? response.json() as Promise<ListingRow[]> : []);
      const byId = new Map([...mine, ...published].map((row) => [row.id, row]));
      setRows(ids.map((id) => byId.get(id) ?? { id, name: id, species: "", breed: "", city: "", description: "", status: "unavailable" }));
    }).catch(() => setRows([]));
  }, [config, session]);
  return <ul className="space-y-2">{rows.map((row) => <li key={row.id} className="rounded-3xl bg-paper p-4 text-sm">{row.name} · {row.status}</li>)}{rows.length === 0 && <p>{copy.favorites}</p>}</ul>;
}

function Pets({ config, session, copy, run }: PanelProps) {
  const [rows, setRows] = useState<PetRow[]>([]);
  const [selected, setSelected] = useState<string>("");
  const [name, setName] = useState("");
  const [breed, setBreed] = useState("");
  const [age, setAge] = useState("1");
  const [weight, setWeight] = useState("5");
  const [notes, setNotes] = useState("");
  const reload = () => pets(config, session).then(setRows);
  useEffect(() => { reload().catch(() => setRows([])); }, [config, session]);
  const current = rows.find((row) => row.id === selected);
  useEffect(() => {
    if (!current) return;
    setName(current.name);
    setBreed(current.breed ?? "");
    setAge(String(current.age));
    setWeight(String(current.weight));
    setNotes(current.care_notes ?? "");
  }, [current]);
  const body = { name: name.trim(), animal_type: current?.animal_type ?? "dog", breed, age: Number(age), weight: Number(weight), care_notes: notes };
  const valid = body.name.length > 0 && body.name.length <= 60 && body.age >= 0 && body.age <= 80 && body.weight > 0 && body.weight <= 300;
  return (
    <div className="grid gap-4 md:grid-cols-2">
      <ul className="space-y-2">
        {rows.map((row) => (
          <li key={row.id}><button type="button" className="w-full rounded-3xl bg-paper p-4 text-left" onClick={() => setSelected(row.id)}>{row.name} · {row.animal_type}</button></li>
        ))}
      </ul>
      <form className="space-y-2" onSubmit={(event) => {
        event.preventDefault();
        if (!valid) return;
        run(async () => {
          await savePet(config, session, body, current?.id);
          setSelected("");
          await reload();
        });
      }}>
        <input className="w-full rounded-2xl bg-paper p-3" value={name} onChange={(event) => setName(event.target.value)} />
        <input className="w-full rounded-2xl bg-paper p-3" value={breed} onChange={(event) => setBreed(event.target.value)} />
        <input className="w-full rounded-2xl bg-paper p-3" value={age} onChange={(event) => setAge(event.target.value)} />
        <input className="w-full rounded-2xl bg-paper p-3" value={weight} onChange={(event) => setWeight(event.target.value)} />
        <textarea className="w-full rounded-2xl bg-paper p-3" value={notes} onChange={(event) => setNotes(event.target.value)} />
        <button className="rounded-full bg-forest px-4 py-2 text-sm text-cream" type="submit" disabled={!valid}>{current ? copy.save : copy.publish}</button>
        {current && (
          <>
            <input type="file" accept="image/jpeg" onChange={(event) => {
              const file = event.target.files?.[0];
              if (!file) return;
              run(async () => { await uploadPetPhoto(config, session, current.id, file); await reload(); });
            }} />
            <button type="button" onClick={() => run(async () => { await deletePet(config, session, current.id); setSelected(""); await reload(); })}>{copy.archive}</button>
          </>
        )}
      </form>
    </div>
  );
}

function Bookings({ config, session, copy, run }: PanelProps) {
  const [rows, setRows] = useState<BookingRow[]>([]);
  const [options, setOptions] = useState<ServiceRow[]>([]);
  const [animals, setAnimals] = useState<PetRow[]>([]);
  const [serviceId, setServiceId] = useState("");
  const [petId, setPetId] = useState("");
  const [start, setStart] = useState("");
  const [hours, setHours] = useState("1");
  const [notes, setNotes] = useState("");
  const [result, setResult] = useState("");
  const reload = () => bookings(config, session).then(setRows);
  useEffect(() => {
    reload().catch(() => setRows([]));
    services(config, session).then(setOptions).catch(() => setOptions([]));
    pets(config, session).then(setAnimals).catch(() => setAnimals([]));
    const onSync = () => { reload().catch(() => undefined); };
    window.addEventListener("miyav-sync", onSync);
    return () => window.removeEventListener("miyav-sync", onSync);
  }, [config, session]);
  const service = options.find((item) => item.id === serviceId);
  const span = Math.max(1, Number(hours) || 1);
  const total = service ? Number(service.price) * Math.ceil(span / (service.unit === "day" ? 24 : 1)) : 0;
  return (
    <div className="space-y-4">
      <form className="space-y-2 rounded-3xl bg-paper p-4" onSubmit={(event) => {
        event.preventDefault();
        if (!service || !petId || !start) return;
        const starts = new Date(start);
        const ends = new Date(starts.getTime() + span * 3600 * 1000);
        run(async () => {
          const id = await createBooking(config, session, {
            serviceId: service.id, petId, starts: starts.toISOString(), ends: ends.toISOString(), total, notes,
          });
          setResult(String(id ?? ""));
          await reload();
        });
      }}>
        <select className="w-full rounded-2xl bg-cream p-3" value={serviceId} onChange={(event) => setServiceId(event.target.value)}>
          <option value="">{copy.bookings}</option>
          {options.map((item) => <option key={item.id} value={item.id}>{item.kind} · {item.price}/{item.unit}</option>)}
        </select>
        <select className="w-full rounded-2xl bg-cream p-3" value={petId} onChange={(event) => setPetId(event.target.value)}>
          <option value="">{copy.pets}</option>
          {animals.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
        </select>
        <input className="w-full rounded-2xl bg-cream p-3" type="datetime-local" value={start} onChange={(event) => setStart(event.target.value)} />
        <input className="w-full rounded-2xl bg-cream p-3" value={hours} onChange={(event) => setHours(event.target.value)} />
        <textarea className="w-full rounded-2xl bg-cream p-3" value={notes} onChange={(event) => setNotes(event.target.value)} />
        <p className="text-sm">{total} AZN</p>
        <button className="rounded-full bg-forest px-4 py-2 text-sm text-cream" type="submit" disabled={!service || !petId || !start}>{copy.publish}</button>
        {result && <p>{copy.saved} {result}</p>}
      </form>
      <ul className="space-y-3">
        {rows.map((row) => (
          <li key={row.id} className="rounded-3xl bg-paper p-4 text-sm">
            <p>{row.service_kind} · {row.status} · {row.total_price}</p>
            <p className="text-ink/60">{row.starts_at}</p>
            {row.status === "pending" && row.sitter_id === session.userId && (
              <button type="button" onClick={() => run(async () => { await transitionBooking(config, session, row.id, "accepted"); await reload(); })}>accepted</button>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}

function Messages({ config, session, copy, run }: PanelProps) {
  const [rows, setRows] = useState<Conversation[]>([]);
  const [open, setOpen] = useState<string>("");
  const [thread, setThread] = useState<{ id: string; body: string | null; sender_id: string }[]>([]);
  const [text, setText] = useState("");
  useEffect(() => {
    const load = () => conversations(config, session).then(setRows).catch(() => setRows([]));
    load();
    const onSync = () => load();
    window.addEventListener("miyav-sync", onSync);
    return () => window.removeEventListener("miyav-sync", onSync);
  }, [config, session]);
  useEffect(() => { if (open) messages(config, session, open).then(setThread).catch(() => setThread([])); }, [config, session, open]);
  return (
    <div className="grid gap-4 md:grid-cols-2">
      <ul>{rows.map((row) => <li key={row.id}><button type="button" onClick={() => setOpen(row.id)}>{row.other_name} {row.unread ? "•" : ""}<span className="block text-xs">{row.last_body}</span></button></li>)}</ul>
      <div>
        {thread.map((item) => <p key={item.id} className="text-sm">{item.body}</p>)}
        {open && (
          <form onSubmit={(event) => { event.preventDefault(); run(async () => { await sendMessage(config, session, open, text); setText(""); setThread(await messages(config, session, open)); }); }}>
            <input className="w-full rounded-2xl bg-paper p-3" value={text} onChange={(event) => setText(event.target.value)} />
            <button type="submit">{copy.send}</button>
          </form>
        )}
      </div>
    </div>
  );
}

function Notifications({ config, session, copy }: Omit<PanelProps, "run">) {
  const [rows, setRows] = useState<Notice[]>([]);
  useEffect(() => {
    const load = () => notifications(config, session).then(setRows).catch(() => setRows([]));
    load();
    const onSync = () => load();
    window.addEventListener("miyav-sync", onSync);
    const timer = window.setInterval(() => load(), 30000);
    return () => {
      window.removeEventListener("miyav-sync", onSync);
      window.clearInterval(timer);
    };
  }, [config, session]);
  return <ul className="space-y-2">{rows.map((row) => <li key={row.id} className="rounded-3xl bg-paper p-4 text-sm"><strong>{row.title}</strong><p>{row.body}</p></li>)}{rows.length === 0 && <p>{copy.notifications}</p>}</ul>;
}

function Wallet({ config, session, copy }: Omit<PanelProps, "run">) {
  const [balance, setBalance] = useState<Record<string, string | number | null> | null>(null);
  const [rows, setRows] = useState<{ id: string; amount: number; status: string; created_at: string }[]>([]);
  const [failed, setFailed] = useState("");
  useEffect(() => {
    wallet(config, session).then((list) => setBalance(list[0] ?? null)).catch((exception: Error) => setFailed(exception.message));
    withdrawals(config, session).then(setRows).catch(() => setRows([]));
  }, [config, session]);
  return (
    <div className="space-y-3 text-sm">
      <p>{copy.wallet}</p>
      {failed && <p>{failed}</p>}
      {balance && <pre className="overflow-auto rounded-3xl bg-paper p-4">{JSON.stringify(balance, null, 2)}</pre>}
      <ul>{rows.map((row) => <li key={row.id}>{row.created_at} · {row.amount} · {row.status}</li>)}</ul>
    </div>
  );
}

function Reset({ copy, config, run }: { copy: AccountCopy; config: NonNullable<ReturnType<typeof publicConfig>>; run: (work: () => Promise<void>) => Promise<void> }) {
  const [password, setPassword] = useState("");
  return (
    <form className="max-w-md space-y-3" onSubmit={(event) => {
      event.preventDefault();
      const token = new URLSearchParams(window.location.hash.slice(1)).get("access_token");
      run(async () => {
        if (!token) throw new Error(copy.reset);
        const { updatePassword } = await import("@/lib/session");
        await updatePassword(config, token, password);
      });
    }}>
      <input className="w-full rounded-2xl bg-paper p-3" type="password" value={password} onChange={(event) => setPassword(event.target.value)} />
      <button className="rounded-full bg-forest px-4 py-2 text-sm text-cream" type="submit">{copy.reset}</button>
    </form>
  );
}

type PanelProps = {
  config: NonNullable<ReturnType<typeof publicConfig>>;
  session: NonNullable<ReturnType<typeof loadSession>>;
  copy: AccountCopy;
  run: (work: () => Promise<void>) => Promise<void>;
};
