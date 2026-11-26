import { publicConfig, type PublicConfig, type Session } from "@/lib/catalog";

const KEY = "miyav.session";
export const TERMS_VERSION = "2026-11-10";

export type AuthResult = { session: Session | null; needsConfirmation: boolean };

export function loadSession(): Session | null {
  if (typeof window === "undefined") return null;
  const raw = localStorage.getItem(KEY);
  if (!raw) return null;
  try {
    const parsed = JSON.parse(raw) as Session;
    if (!parsed.accessToken || !parsed.userId) return null;
    return parsed;
  } catch {
    return null;
  }
}

export function saveSession(session: Session) {
  localStorage.setItem(KEY, JSON.stringify(session));
}

export function clearSession() {
  localStorage.removeItem(KEY);
}

async function authError(response: Response): Promise<never> {
  let detail = String(response.status);
  try {
    const body = (await response.json()) as { msg?: string; error_description?: string; message?: string };
    detail = body.msg || body.error_description || body.message || detail;
  } catch {
    detail = String(response.status);
  }
  throw new Error(detail);
}

export async function register(config: PublicConfig, email: string, password: string, fullName: string): Promise<AuthResult> {
  const response = await fetch(`${config.url}/auth/v1/signup`, {
    method: "POST",
    headers: { apikey: config.key, "Content-Type": "application/json" },
    body: JSON.stringify({
      email,
      password,
      data: { full_name: fullName, terms_version: TERMS_VERSION },
    }),
  });
  if (!response.ok) await authError(response);
  const body = (await response.json()) as {
    access_token?: string;
    user?: { id: string; email?: string };
  };
  if (!body.access_token || !body.user) return { session: null, needsConfirmation: true };
  const session = { accessToken: body.access_token, userId: body.user.id, email: body.user.email ?? email };
  saveSession(session);
  return { session, needsConfirmation: false };
}

export async function recover(config: PublicConfig, email: string) {
  const redirect = `${window.location.origin}/account/reset`;
  const response = await fetch(`${config.url}/auth/v1/recover`, {
    method: "POST",
    headers: { apikey: config.key, "Content-Type": "application/json" },
    body: JSON.stringify({ email, redirect_to: redirect }),
  });
  if (!response.ok) await authError(response);
}

export async function updatePassword(config: PublicConfig, accessToken: string, password: string) {
  const response = await fetch(`${config.url}/auth/v1/user`, {
    method: "PUT",
    headers: { apikey: config.key, Authorization: `Bearer ${accessToken}`, "Content-Type": "application/json" },
    body: JSON.stringify({ password }),
  });
  if (!response.ok) await authError(response);
}

export function requireConfig(): PublicConfig {
  const config = publicConfig();
  if (!config) throw new Error("missing-config");
  return config;
}
