import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  MemoryWaitlistStore,
  WaitlistError,
  joinWaitlist,
  normalizeEmail,
  waitlistDocId,
} from "../src/waitlist.js";

describe("joinWaitlist", () => {
  it("stores a normalized email once", async () => {
    const store = new MemoryWaitlistStore();
    const first = await joinWaitlist({
      data: { email: "  Reader@Example.COM ", platform: "Android" },
      store,
      nowMs: 1_000,
    });
    assert.equal(first.stored, true);
    const second = await joinWaitlist({
      data: { email: "reader@example.com", platform: "ios" },
      store,
      nowMs: 2_000,
    });
    assert.equal(second.stored, false);
    assert.equal(store.docs.size, 1);
    const saved = store.docs.get(waitlistDocId("reader@example.com"));
    assert.equal(saved?.email, "reader@example.com");
    assert.equal(saved?.platform, "android");
    assert.equal(saved?.createdAt, 1_000);
  });

  it("rejects a bad email or platform", async () => {
    assert.throws(
      () => normalizeEmail("not-an-email"),
      (error: unknown) => error instanceof WaitlistError && error.code === "invalid-argument",
    );
    const store = new MemoryWaitlistStore();
    await assert.rejects(
      () => joinWaitlist({ data: { email: "reader@example.com", platform: "desktop" }, store, nowMs: 1 }),
      (error: unknown) => error instanceof WaitlistError && error.code === "invalid-argument",
    );
    assert.equal(store.docs.size, 0);
  });
});
