export const TUTOR_DAILY_HARD_MAX_SECONDS = 1800;
export const TUTOR_CALL_HARD_MAX_SECONDS = 480;
const DATE_RE = /^\d{4}-\d{2}-\d{2}$/;

export class UsageError extends Error {
  constructor(
    readonly code: "unauthenticated" | "invalid-argument",
    message: string,
  ) {
    super(message);
    this.name = "UsageError";
  }
}

export type UsageRequest = {
  uid: string;
  date: string;
  addSeconds: number;
};

export interface UsageStore {
  addTutorSeconds(uid: string, date: string, addSeconds: number): Promise<number>;
}

export function parseUsageRequest(uid: string | undefined, data: unknown): UsageRequest {
  if (!uid) {
    throw new UsageError("unauthenticated", "Sign in before recording tutor usage");
  }
  const body = (data ?? {}) as { date?: unknown; addSeconds?: unknown };
  const date = typeof body.date === "string" ? body.date : "";
  if (!DATE_RE.test(date)) {
    throw new UsageError("invalid-argument", "date must be YYYY-MM-DD");
  }
  const addSeconds = typeof body.addSeconds === "number" ? body.addSeconds : Number.NaN;
  if (!Number.isInteger(addSeconds) || addSeconds < 1 || addSeconds > TUTOR_CALL_HARD_MAX_SECONDS) {
    throw new UsageError("invalid-argument", "addSeconds must be an integer from 1 to 480");
  }
  return { uid, date, addSeconds };
}

export async function recordTutorUsage(input: {
  uid?: string;
  data: unknown;
  store: UsageStore;
}): Promise<{ tutorSeconds: number }> {
  const request = parseUsageRequest(input.uid, input.data);
  const tutorSeconds = await input.store.addTutorSeconds(
    request.uid,
    request.date,
    request.addSeconds,
  );
  return { tutorSeconds };
}

export function clampTutorSeconds(current: number, addSeconds: number): number {
  const used = Number.isFinite(current) ? Math.max(0, Math.floor(current)) : 0;
  return Math.min(TUTOR_DAILY_HARD_MAX_SECONDS, used + addSeconds);
}
