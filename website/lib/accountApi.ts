import type { PublicConfig, Session } from "@/lib/catalog";

export type Profile = {
  id: string;
  full_name: string;
  city: string | null;
  bio: string | null;
  preferred_language: string | null;
};

export type Conversation = {
  id: string;
  other_name: string | null;
  last_body: string | null;
  unread: boolean;
};

export type Notice = { id: string; title: string; body: string; created_at: string; read_at: string | null };
export type WalletRow = Record<string, string | number | null>;
export type BookingRow = {
  id: string;
  status: string;
  starts_at: string | null;
  ends_at: string | null;
  total_price: number | null;
  service_kind: string | null;
  owner_id: string;
  sitter_id: string;
};

async function call<T>(config: PublicConfig, session: Session, path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${config.url}${path}`, {
    ...init,
    headers: {
      apikey: config.key,
      Authorization: `Bearer ${session.accessToken}`,
      Accept: "application/json",
      "Content-Type": "application/json",
      ...(init?.headers ?? {}),
    },
  });
  if (!response.ok) {
    let detail = String(response.status);
    try {
      const body = (await response.json()) as { message?: string };
      detail = body.message || detail;
    } catch {
      detail = String(response.status);
    }
    throw new Error(detail);
  }
  if (response.status === 204) return undefined as T;
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

export function profile(config: PublicConfig, session: Session) {
  return call<Profile[]>(
    config,
    session,
    `/rest/v1/profiles?id=eq.${session.userId}&select=id,full_name,city,bio,preferred_language`,
  ).then((rows) => rows[0] ?? null);
}

export function saveProfile(config: PublicConfig, session: Session, patch: Partial<Profile>) {
  return call(
    config,
    session,
    `/rest/v1/profiles?id=eq.${session.userId}`,
    { method: "PATCH", body: JSON.stringify(patch), headers: { Prefer: "return=minimal" } },
  );
}

export function favoriteIds(config: PublicConfig, session: Session) {
  return call<{ listing_id: string }[]>(config, session, "/rest/v1/adoption_favorites?select=listing_id").then((rows) =>
    rows.map((row) => row.listing_id),
  );
}

export function addFavorite(config: PublicConfig, session: Session, listingId: string) {
  return call(config, session, "/rest/v1/adoption_favorites", {
    method: "POST",
    body: JSON.stringify({ listing_id: listingId }),
    headers: { Prefer: "resolution=ignore-duplicates,return=minimal" },
  });
}

export function removeFavorite(config: PublicConfig, session: Session, listingId: string) {
  return call(config, session, `/rest/v1/adoption_favorites?listing_id=eq.${listingId}`, { method: "DELETE" });
}

export function conversations(config: PublicConfig, session: Session) {
  return call<Conversation[]>(config, session, "/rest/v1/rpc/my_conversations", { method: "POST", body: "{}" });
}

export function messages(config: PublicConfig, session: Session, conversationId: string) {
  return call<{ id: string; body: string | null; sender_id: string; created_at: string }[]>(
    config,
    session,
    `/rest/v1/messages?select=id,body,sender_id,created_at&conversation_id=eq.${conversationId}&order=created_at.asc&limit=100`,
  );
}

export function sendMessage(config: PublicConfig, session: Session, conversationId: string, body: string) {
  return call(config, session, "/rest/v1/messages", {
    method: "POST",
    body: JSON.stringify({ conversation_id: conversationId, body }),
    headers: { Prefer: "return=minimal" },
  });
}

export function notifications(config: PublicConfig, session: Session) {
  return call<Notice[]>(
    config,
    session,
    "/rest/v1/notifications?select=id,title,body,created_at,read_at&order=created_at.desc&limit=50",
  );
}

export function wallet(config: PublicConfig, session: Session) {
  return call<WalletRow[]>(config, session, "/rest/v1/rpc/my_wallet", { method: "POST", body: "{}" });
}

export function withdrawals(config: PublicConfig, session: Session) {
  return call<{ id: string; amount: number; status: string; created_at: string }[]>(
    config,
    session,
    `/rest/v1/withdrawals?select=id,amount,status,created_at&walker_id=eq.${session.userId}&order=created_at.desc&limit=30`,
  );
}

export function bookings(config: PublicConfig, session: Session) {
  return call<BookingRow[]>(
    config,
    session,
    `/rest/v1/bookings?select=id,status,starts_at,ends_at,total_price,service_kind,owner_id,sitter_id&or=(owner_id.eq.${session.userId},sitter_id.eq.${session.userId})&order=created_at.desc&limit=40`,
  );
}

export function transitionBooking(config: PublicConfig, session: Session, bookingId: string, status: string) {
  return call(config, session, "/rest/v1/rpc/transition_booking", {
    method: "POST",
    body: JSON.stringify({ p_booking_id: bookingId, p_status: status }),
  });
}

export async function uploadListingPhoto(config: PublicConfig, session: Session, listingId: string, file: File) {
  if (!["image/jpeg", "image/png", "image/webp"].includes(file.type) || file.size > 2 * 1024 * 1024) {
    throw new Error("photo");
  }
  const path = `${session.userId}/${listingId}/${crypto.randomUUID()}.jpg`;
  const response = await fetch(`${config.url}/storage/v1/object/adoptions/${path}`, {
    method: "POST",
    headers: { apikey: config.key, Authorization: `Bearer ${session.accessToken}`, "Content-Type": file.type },
    body: file,
  });
  if (!response.ok) throw new Error("upload");
  return path;
}

export function createListing(
  config: PublicConfig,
  session: Session,
  body: Record<string, unknown>,
) {
  return call(config, session, "/rest/v1/adoption_listings", {
    method: "POST",
    body: JSON.stringify(body),
    headers: { Prefer: "return=minimal" },
  });
}

export function patchListing(config: PublicConfig, session: Session, id: string, body: Record<string, unknown>) {
  return call(config, session, `/rest/v1/adoption_listings?id=eq.${id}&owner_id=eq.${session.userId}`, {
    method: "PATCH",
    body: JSON.stringify(body),
    headers: { Prefer: "return=minimal" },
  });
}

export type PetRow = {
  id: string;
  name: string;
  animal_type: string;
  breed: string | null;
  age: number;
  weight: number;
  photo_path: string | null;
  care_notes: string | null;
};

export function pets(config: PublicConfig, session: Session) {
  return call<PetRow[]>(
    config,
    session,
    `/rest/v1/pets?select=id,name,animal_type,breed,age,weight,photo_path,care_notes&owner_id=eq.${session.userId}&order=created_at.asc`,
  );
}

export function savePet(config: PublicConfig, session: Session, pet: Partial<PetRow> & { name: string }, id?: string) {
  const body = {
    name: pet.name,
    animal_type: pet.animal_type ?? "dog",
    breed: pet.breed ?? "",
    age: pet.age,
    weight: pet.weight,
    care_notes: pet.care_notes ?? "",
  };
  if (!id) {
    return call(config, session, "/rest/v1/pets", {
      method: "POST",
      body: JSON.stringify({ ...body, owner_id: session.userId }),
      headers: { Prefer: "return=representation" },
    });
  }
  return call(config, session, `/rest/v1/pets?id=eq.${id}&owner_id=eq.${session.userId}`, {
    method: "PATCH",
    body: JSON.stringify(body),
    headers: { Prefer: "return=minimal" },
  });
}

export function deletePet(config: PublicConfig, session: Session, id: string) {
  return call(config, session, `/rest/v1/pets?id=eq.${id}&owner_id=eq.${session.userId}`, { method: "DELETE" });
}

export async function uploadPetPhoto(config: PublicConfig, session: Session, petId: string, file: File) {
  const bytes = new Uint8Array(await file.arrayBuffer());
  if (file.type !== "image/jpeg" || bytes.length < 3 || bytes[0] !== 0xff || bytes[1] !== 0xd8 || bytes.length > 5 * 1024 * 1024) {
    throw new Error("photo");
  }
  const path = `${session.userId}/${petId}/${crypto.randomUUID()}.jpg`;
  const response = await fetch(`${config.url}/storage/v1/object/pets/${path}`, {
    method: "POST",
    headers: { apikey: config.key, Authorization: `Bearer ${session.accessToken}`, "Content-Type": "image/jpeg" },
    body: bytes,
  });
  if (!response.ok) throw new Error("upload");
  try {
    await call(config, session, `/rest/v1/pets?id=eq.${petId}&owner_id=eq.${session.userId}`, {
      method: "PATCH",
      body: JSON.stringify({ photo_path: path }),
      headers: { Prefer: "return=minimal" },
    });
  } catch (error) {
    await fetch(`${config.url}/storage/v1/object/pets/${path}`, {
      method: "DELETE",
      headers: { apikey: config.key, Authorization: `Bearer ${session.accessToken}` },
    });
    throw error;
  }
}

export async function deleteStorage(config: PublicConfig, session: Session, bucket: string, path: string) {
  const response = await fetch(`${config.url}/storage/v1/object/${bucket}/${path}`, {
    method: "DELETE",
    headers: { apikey: config.key, Authorization: `Bearer ${session.accessToken}` },
  });
  if (!response.ok) throw new Error("upload");
}

export type ServiceRow = { id: string; kind: string; price: number; unit: string; sitter_id: string };

export function services(config: PublicConfig, session: Session) {
  return call<ServiceRow[]>(config, session, "/rest/v1/services?select=id,kind,price,unit,sitter_id&active=eq.true&limit=80");
}

export function createBooking(
  config: PublicConfig,
  session: Session,
  input: { serviceId: string; petId: string; starts: string; ends: string; total: number; notes: string },
) {
  return call(config, session, "/rest/v1/rpc/create_booking", {
    method: "POST",
    body: JSON.stringify({
      p_service_id: input.serviceId,
      p_pet_id: input.petId,
      p_starts_at: input.starts,
      p_ends_at: input.ends,
      p_expected_total: input.total,
      p_notes: input.notes,
    }),
  });
}

