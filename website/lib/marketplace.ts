export type RateSource = "promotion" | "provider" | "category" | "global";

export type CommissionRule = {
  source: RateSource;
  category?: string;
  providerId?: string;
  rateBps: number;
  fixedFee: number;
  active: boolean;
};

export type MoneyQuote = {
  price: number;
  rateBps: number;
  fixedFee: number;
  platformAmount: number;
  providerAmount: number;
  currency: "AZN";
  source: RateSource;
};

const STATUSES = [
  "draft",
  "pending",
  "accepted",
  "rejected",
  "awaiting_payment",
  "paid",
  "in_progress",
  "completed",
  "cancelled",
  "disputed",
  "refunded",
] as const;

export type BookingStatus = (typeof STATUSES)[number];

const NEXT: Record<BookingStatus, BookingStatus[]> = {
  draft: ["pending", "cancelled"],
  pending: ["accepted", "rejected", "cancelled"],
  accepted: ["awaiting_payment", "cancelled"],
  awaiting_payment: ["paid", "cancelled"],
  paid: ["in_progress", "cancelled", "refunded"],
  in_progress: ["completed", "disputed", "cancelled"],
  completed: ["disputed"],
  disputed: ["refunded", "completed"],
  rejected: [],
  cancelled: [],
  refunded: [],
};

export function bookingStatus(value: string): BookingStatus {
  const stored = value === "declined" ? "rejected" : value;
  if (!STATUSES.includes(stored as BookingStatus)) {
    throw new Error(`Unknown booking status: ${value}`);
  }
  return stored as BookingStatus;
}

export function advance(from: BookingStatus, next: BookingStatus): BookingStatus {
  if (!NEXT[from].includes(next)) throw new Error("INVALID_TRANSITION");
  return next;
}

function cents(value: number): number {
  return Math.round((value + Number.EPSILON) * 100) / 100;
}

/** Same precedence as the Android CommissionSchedule: promotion, provider, category, then global. */
export function quote(price: number, rules: CommissionRule[], category?: string, providerId?: string): MoneyQuote {
  if (!Number.isFinite(price) || price < 0) throw new Error("price");
  const active = rules.filter((rule) => rule.active);
  const global = [...active].reverse().find((rule) => rule.source === "global");
  if (!global) throw new Error("A global commission rule is required");
  const match =
    active.find((rule) => rule.source === "promotion" && rule.category === category) ??
    active.find((rule) => rule.source === "provider" && rule.providerId === providerId) ??
    active.find((rule) => rule.source === "category" && rule.category === category) ??
    global;
  const variable = cents(price * (match.rateBps / 10_000));
  let platform = cents(variable + match.fixedFee);
  const rounded = cents(price);
  if (platform > rounded) platform = rounded;
  return {
    price: rounded,
    rateBps: match.rateBps,
    fixedFee: match.fixedFee,
    platformAmount: platform,
    providerAmount: cents(rounded - platform),
    currency: "AZN",
    source: match.source,
  };
}

export function exampleSchedule(globalBps: number, fixedFee = 0): CommissionRule[] {
  if (globalBps < 0 || globalBps > 10_000 || fixedFee < 0) throw new Error("commission");
  return [{ source: "global", rateBps: globalBps, fixedFee, active: true }];
}

export type MatingDraft = {
  name: string;
  breed: string;
  ageMonths: number;
  weightKg: number;
  description: string;
  healthNotes: string;
  photoName: string;
};

export function validateMating(draft: MatingDraft): boolean {
  const name = draft.name.trim();
  const breed = draft.breed.trim();
  const description = draft.description.trim();
  return (
    name.length >= 1 &&
    name.length <= 80 &&
    breed.length >= 1 &&
    breed.length <= 80 &&
    draft.ageMonths >= 0 &&
    draft.ageMonths <= 360 &&
    draft.weightKg > 0 &&
    draft.weightKg <= 200 &&
    description.length >= 10 &&
    description.length <= 2000 &&
    draft.healthNotes.trim().length <= 1000 &&
    draft.photoName.trim().length > 0
  );
}

export const HEALTH_DISCLAIMER =
  "Health, vaccination and pedigree notes are supplied by the owner and are not certified veterinary records.";

export const TEST_PAYMENT = { provider: "test", environment: "test", simulated: true } as const;
