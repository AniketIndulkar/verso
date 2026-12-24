export const PAIRING_CODE_TTL_MS = 10 * 60 * 1000;
export const PAIRING_RATE_WINDOW_MS = 10 * 60 * 1000;
export const PAIRING_RATE_MAX_FAILURES = 8;

export type PairingRecord = {
  uid: string;
  expiresAtMs: number;
  used: boolean;
};

export type AttemptWindow = {
  count: number;
  windowStartMs: number;
};

export interface PairingStore {
  get(code: string): Promise<PairingRecord | null>;
  put(code: string, record: PairingRecord): Promise<void>;
  /** Marks unused code as used. Returns false if missing or already used. */
  consume(code: string): Promise<boolean>;
  invalidateUnusedForUid(uid: string): Promise<void>;
  getAttempts(key: string): Promise<AttemptWindow | null>;
  setAttempts(key: string, value: AttemptWindow): Promise<void>;
}

export type CreatedPairingCode = {
  code: string;
  expiresAt: number;
};

export class PairingError extends Error {
  constructor(
    readonly code:
      | "unauthenticated"
      | "invalid-argument"
      | "not-found"
      | "resource-exhausted"
      | "failed-precondition",
    message: string,
  ) {
    super(message);
    this.name = "PairingError";
  }
}

export function isSixDigitCode(code: unknown): code is string {
  return typeof code === "string" && /^\d{6}$/.test(code);
}

export function generatePairingCode(randomInt: (maxExclusive: number) => number): string {
  return randomInt(1_000_000).toString().padStart(6, "0");
}

export async function createPairingCode(args: {
  uid: string | undefined;
  store: PairingStore;
  nowMs: number;
  randomInt: (maxExclusive: number) => number;
}): Promise<CreatedPairingCode> {
  if (!args.uid) {
    throw new PairingError("unauthenticated", "Sign in before creating a pairing code.");
  }
  await args.store.invalidateUnusedForUid(args.uid);
  for (let attempt = 0; attempt < 12; attempt += 1) {
    const code = generatePairingCode(args.randomInt);
    const existing = await args.store.get(code);
    if (existing && !existing.used && existing.expiresAtMs > args.nowMs) {
      continue;
    }
    const expiresAt = args.nowMs + PAIRING_CODE_TTL_MS;
    await args.store.put(code, { uid: args.uid, expiresAtMs: expiresAt, used: false });
    return { code, expiresAt };
  }
  throw new PairingError("resource-exhausted", "Could not allocate a pairing code.");
}

export async function redeemPairingCode(args: {
  code: unknown;
  clientKey: string;
  store: PairingStore;
  nowMs: number;
  mintCustomToken: (uid: string) => Promise<string>;
}): Promise<{ customToken: string; uid: string }> {
  if (!isSixDigitCode(args.code)) {
    throw new PairingError("invalid-argument", "Enter the 6-digit pairing code.");
  }
  await assertNotRateLimited(args.store, args.clientKey, args.nowMs);

  const record = await args.store.get(args.code);
  const expired = !record || record.used || record.expiresAtMs <= args.nowMs;
  if (expired) {
    await recordFailure(args.store, args.clientKey, args.nowMs);
    throw new PairingError("not-found", "That pairing code is invalid or expired.");
  }

  const consumed = await args.store.consume(args.code);
  if (!consumed) {
    await recordFailure(args.store, args.clientKey, args.nowMs);
    throw new PairingError("not-found", "That pairing code is invalid or expired.");
  }

  const customToken = await args.mintCustomToken(record.uid);
  return { customToken, uid: record.uid };
}

async function assertNotRateLimited(
  store: PairingStore,
  key: string,
  nowMs: number,
): Promise<void> {
  const current = await store.getAttempts(key);
  if (!current) return;
  if (nowMs - current.windowStartMs >= PAIRING_RATE_WINDOW_MS) return;
  if (current.count >= PAIRING_RATE_MAX_FAILURES) {
    throw new PairingError("resource-exhausted", "Too many pairing attempts. Try again later.");
  }
}

async function recordFailure(store: PairingStore, key: string, nowMs: number): Promise<void> {
  const current = await store.getAttempts(key);
  if (!current || nowMs - current.windowStartMs >= PAIRING_RATE_WINDOW_MS) {
    await store.setAttempts(key, { count: 1, windowStartMs: nowMs });
    return;
  }
  await store.setAttempts(key, {
    count: current.count + 1,
    windowStartMs: current.windowStartMs,
  });
}

export class MemoryPairingStore implements PairingStore {
  readonly codes = new Map<string, PairingRecord>();
  readonly attempts = new Map<string, AttemptWindow>();

  async get(code: string): Promise<PairingRecord | null> {
    return this.codes.get(code) ?? null;
  }

  async put(code: string, record: PairingRecord): Promise<void> {
    this.codes.set(code, { ...record });
  }

  async consume(code: string): Promise<boolean> {
    const record = this.codes.get(code);
    if (!record || record.used) return false;
    this.codes.set(code, { ...record, used: true });
    return true;
  }

  async invalidateUnusedForUid(uid: string): Promise<void> {
    for (const [code, record] of this.codes) {
      if (record.uid === uid && !record.used) {
        this.codes.set(code, { ...record, used: true });
      }
    }
  }

  async getAttempts(key: string): Promise<AttemptWindow | null> {
    return this.attempts.get(key) ?? null;
  }

  async setAttempts(key: string, value: AttemptWindow): Promise<void> {
    this.attempts.set(key, { ...value });
  }
}
