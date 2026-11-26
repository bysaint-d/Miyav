export type PublicConfig = { url: string; key: string };

export function publicConfig(): PublicConfig | null {
  const url = process.env.NEXT_PUBLIC_SUPABASE_URL?.replace(/\/$/, "");
  const key = process.env.NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY;
  if (!url || !key) return null;
  return { url, key };
}

export type ListingRow = {
  id: string;
  name: string;
  species: string;
  breed: string | null;
  city: string;
  description: string;
  status: string;
  photos?: string[] | null;
};

export type PlaceRow = {
  id: string;
  kind: string;
  name: string;
  address: string | null;
  phone: string | null;
  verified: boolean;
};

export type Session = { accessToken: string; email: string; userId: string };

async function rest<T>(config: PublicConfig, path: string, token?: string): Promise<T> {
  const response = await fetch(`${config.url}${path}`, {
    headers: {
      apikey: config.key,
      Authorization: `Bearer ${token ?? config.key}`,
      Accept: "application/json",
    },
  });
  if (!response.ok) throw new Error(String(response.status));
  return response.json() as Promise<T>;
}

export function publishedListings(config: PublicConfig): Promise<ListingRow[]> {
  return rest(
    config,
    "/rest/v1/adoption_listings?select=id,name,species,breed,city,description,status,photos&status=eq.active&order=created_at.desc&limit=60",
  );
}

export function places(config: PublicConfig, kind: string): Promise<PlaceRow[]> {
  return rest(
    config,
    `/rest/v1/places?select=id,kind,name,address,phone,verified&active=eq.true&kind=eq.${kind}&order=name.asc&limit=80`,
  );
}

export function myListings(config: PublicConfig, session: Session): Promise<ListingRow[]> {
  return rest(
    config,
    `/rest/v1/adoption_listings?select=id,name,species,breed,city,description,status,photos&owner_id=eq.${session.userId}&order=updated_at.desc&limit=40`,
    session.accessToken,
  );
}

export async function signIn(config: PublicConfig, email: string, password: string): Promise<Session> {
  const response = await fetch(`${config.url}/auth/v1/token?grant_type=password`, {
    method: "POST",
    headers: { apikey: config.key, "Content-Type": "application/json" },
    body: JSON.stringify({ email, password }),
  });
  if (!response.ok) throw new Error("auth");
  const body = (await response.json()) as { access_token: string; user: { id: string; email: string } };
  return { accessToken: body.access_token, email: body.user.email, userId: body.user.id };
}
