import { createHash } from "node:crypto";

export const WAITLIST_PLATFORMS = ["android", "ios", "chrome", "web"] as const;
export type WaitlistPlatform = (typeof WAITLIST_PLATFORMS)[number];

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export class WaitlistError extends Error {
  constructor(
    readonly code: "invalid-argument",
    message: string,
  ) {
    super(message);
    this.name = "WaitlistError";
  }
}

export type WaitlistEntry = {
  email: string;
  platform: WaitlistPlatform;
  createdAt: number;
};

export interface WaitlistStore {
  /** Returns true when this email was stored for the first time. */
  putIfAbsent(id: string, entry: WaitlistEntry): Promise<boolean>;
}

export function normalizeEmail(raw: unknown): string {
  if (typeof raw !== "string") {
    throw new WaitlistError("invalid-argument", "email is required");
  }
  const email = raw.trim().toLowerCase();
  if (email.length < 3 || email.length > 254 || !EMAIL_RE.test(email)) {
    throw new WaitlistError("invalid-argument", "Enter a valid email address");
  }
  return email;
}

export function parsePlatform(raw: unknown): WaitlistPlatform {
  if (typeof raw !== "string") {
    throw new WaitlistError("invalid-argument", "platform is required");
  }
  const platform = raw.trim().toLowerCase();
  if (!WAITLIST_PLATFORMS.includes(platform as WaitlistPlatform)) {
    throw new WaitlistError("invalid-argument", "platform must be android, ios, chrome, or web");
  }
  return platform as WaitlistPlatform;
}

export function waitlistDocId(email: string): string {
  return createHash("sha256").update(email).digest("hex");
}

export async function joinWaitlist(input: {
  data: unknown;
  store: WaitlistStore;
  nowMs: number;
}): Promise<{ stored: boolean }> {
  const body = (input.data ?? {}) as { email?: unknown; platform?: unknown };
  const email = normalizeEmail(body.email);
  const platform = parsePlatform(body.platform);
  const stored = await input.store.putIfAbsent(waitlistDocId(email), {
    email,
    platform,
    createdAt: input.nowMs,
  });
  return { stored };
}

export class MemoryWaitlistStore implements WaitlistStore {
  readonly docs = new Map<string, WaitlistEntry>();

  async putIfAbsent(id: string, entry: WaitlistEntry): Promise<boolean> {
    if (this.docs.has(id)) return false;
    this.docs.set(id, entry);
    return true;
  }
}
