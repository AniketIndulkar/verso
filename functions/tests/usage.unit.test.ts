import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  UsageError,
  clampTutorSeconds,
  parseUsageRequest,
  recordTutorUsage,
  type UsageStore,
} from "../src/usage.js";

class MemoryUsageStore implements UsageStore {
  readonly docs = new Map<string, number>();

  async addTutorSeconds(uid: string, date: string, addSeconds: number): Promise<number> {
    const key = `${uid}/${date}`;
    const next = clampTutorSeconds(this.docs.get(key) ?? 0, addSeconds);
    this.docs.set(key, next);
    return next;
  }
}

describe("recordTutorUsage", () => {
  it("requires auth and a calendar date", () => {
    assert.throws(
      () => parseUsageRequest(undefined, { date: "2026-12-27", addSeconds: 12 }),
      (error: unknown) => error instanceof UsageError && error.code === "unauthenticated",
    );
    assert.throws(
      () => parseUsageRequest("user-a", { date: "27-12-2026", addSeconds: 12 }),
      (error: unknown) => error instanceof UsageError && error.code === "invalid-argument",
    );
    assert.throws(
      () => parseUsageRequest("user-a", { date: "2026-12-27", addSeconds: 0 }),
      (error: unknown) => error instanceof UsageError && error.code === "invalid-argument",
    );
  });

  it("increments tutor seconds and caps at the daily hard max", async () => {
    const store = new MemoryUsageStore();
    const first = await recordTutorUsage({
      uid: "user-a",
      data: { date: "2026-12-27", addSeconds: 300 },
      store,
    });
    assert.equal(first.tutorSeconds, 300);
    const second = await recordTutorUsage({
      uid: "user-a",
      data: { date: "2026-12-27", addSeconds: 480 },
      store,
    });
    assert.equal(second.tutorSeconds, 780);
    store.docs.set("user-a/2026-12-27", 1700);
    const capped = await recordTutorUsage({
      uid: "user-a",
      data: { date: "2026-12-27", addSeconds: 200 },
      store,
    });
    assert.equal(capped.tutorSeconds, 1800);
  });
});
