import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  PAIRING_CODE_TTL_MS,
  PAIRING_RATE_MAX_FAILURES,
  createPairingCode,
  MemoryPairingStore,
  PairingError,
  redeemPairingCode,
} from "../src/pairing.js";

describe("createPairingCode", () => {
  it("requires auth and returns a 6-digit code with a 10-minute TTL", async () => {
    const store = new MemoryPairingStore();
    await assert.rejects(
      () =>
        createPairingCode({
          uid: undefined,
          store,
          nowMs: 1_000,
          randomInt: () => 42,
        }),
      (error: unknown) => error instanceof PairingError && error.code === "unauthenticated",
    );

    const created = await createPairingCode({
      uid: "user-a",
      store,
      nowMs: 1_000,
      randomInt: () => 42,
    });
    assert.equal(created.code, "000042");
    assert.equal(created.expiresAt, 1_000 + PAIRING_CODE_TTL_MS);
  });

  it("invalidates a previous unused code for the same user", async () => {
    const store = new MemoryPairingStore();
    let n = 7;
    const first = await createPairingCode({
      uid: "user-a",
      store,
      nowMs: 1_000,
      randomInt: () => n,
    });
    n = 8;
    await createPairingCode({
      uid: "user-a",
      store,
      nowMs: 2_000,
      randomInt: () => n,
    });
    await assert.rejects(
      () =>
        redeemPairingCode({
          code: first.code,
          clientKey: "ip-1",
          store,
          nowMs: 2_100,
          mintCustomToken: async () => "token",
        }),
      (error: unknown) => error instanceof PairingError && error.code === "not-found",
    );
  });
});

describe("redeemPairingCode", () => {
  it("returns a custom token once, then rejects reuse", async () => {
    const store = new MemoryPairingStore();
    const created = await createPairingCode({
      uid: "user-a",
      store,
      nowMs: 5_000,
      randomInt: () => 123456,
    });
    const redeemed = await redeemPairingCode({
      code: created.code,
      clientKey: "ip-1",
      store,
      nowMs: 6_000,
      mintCustomToken: async (uid) => `token-for-${uid}`,
    });
    assert.equal(redeemed.customToken, "token-for-user-a");
    await assert.rejects(
      () =>
        redeemPairingCode({
          code: created.code,
          clientKey: "ip-1",
          store,
          nowMs: 6_100,
          mintCustomToken: async () => "token",
        }),
      (error: unknown) => error instanceof PairingError && error.code === "not-found",
    );
  });

  it("rejects expired codes", async () => {
    const store = new MemoryPairingStore();
    const created = await createPairingCode({
      uid: "user-a",
      store,
      nowMs: 0,
      randomInt: () => 999999,
    });
    await assert.rejects(
      () =>
        redeemPairingCode({
          code: created.code,
          clientKey: "ip-1",
          store,
          nowMs: PAIRING_CODE_TTL_MS + 1,
          mintCustomToken: async () => "token",
        }),
      (error: unknown) => error instanceof PairingError && error.code === "not-found",
    );
  });

  it("rate-limits repeated failures", async () => {
    const store = new MemoryPairingStore();
    for (let i = 0; i < PAIRING_RATE_MAX_FAILURES; i += 1) {
      await assert.rejects(() =>
        redeemPairingCode({
          code: "000000",
          clientKey: "ip-abuse",
          store,
          nowMs: 10_000 + i,
          mintCustomToken: async () => "token",
        }),
      );
    }
    await assert.rejects(
      () =>
        redeemPairingCode({
          code: "000000",
          clientKey: "ip-abuse",
          store,
          nowMs: 20_000,
          mintCustomToken: async () => "token",
        }),
      (error: unknown) => error instanceof PairingError && error.code === "resource-exhausted",
    );
  });
});
