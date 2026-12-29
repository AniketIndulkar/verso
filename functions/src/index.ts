import { createHash, randomInt } from "node:crypto";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { setGlobalOptions } from "firebase-functions/v2";
import { FirestorePairingStore, FirestoreUsageStore, FirestoreWaitlistStore } from "./firestoreStore.js";
import { createPairingCode as allocatePairingCode, PairingError, redeemPairingCode as consumePairingCode } from "./pairing.js";
import { recordTutorUsage as incrementTutorUsage, UsageError } from "./usage.js";
import { joinWaitlist as storeWaitlistEmail, WaitlistError } from "./waitlist.js";

initializeApp();

const region = process.env.VERSO_REGION || "us-central1";
setGlobalOptions({ region });

const enforceAppCheck = process.env.FUNCTIONS_EMULATOR !== "true";

function clientKey(rawIp: string | undefined): string {
  const ip = rawIp && rawIp.length > 0 ? rawIp : "unknown";
  return createHash("sha256").update(ip).digest("hex").slice(0, 32);
}

function toHttpsError(error: unknown): never {
  if (error instanceof PairingError || error instanceof UsageError || error instanceof WaitlistError) {
    throw new HttpsError(error.code, error.message);
  }
  throw error;
}

export const createPairingCode = onCall(
  { enforceAppCheck },
  async (request) => {
    try {
      const store = new FirestorePairingStore();
      return await allocatePairingCode({
        uid: request.auth?.uid,
        store,
        nowMs: Date.now(),
        randomInt: (max) => randomInt(max),
      });
    } catch (error) {
      toHttpsError(error);
    }
  },
);

export const redeemPairingCode = onCall(
  { enforceAppCheck },
  async (request) => {
    try {
      const store = new FirestorePairingStore();
      const code = (request.data as { code?: unknown } | undefined)?.code;
      const result = await consumePairingCode({
        code,
        clientKey: clientKey(request.rawRequest?.ip),
        store,
        nowMs: Date.now(),
        mintCustomToken: (uid) => getAuth().createCustomToken(uid),
      });
      return { customToken: result.customToken };
    } catch (error) {
      toHttpsError(error);
    }
  },
);

export const recordTutorUsage = onCall(
  { enforceAppCheck },
  async (request) => {
    try {
      return await incrementTutorUsage({
        uid: request.auth?.uid,
        data: request.data,
        store: new FirestoreUsageStore(),
      });
    } catch (error) {
      toHttpsError(error);
    }
  },
);

export const joinWaitlist = onCall(
  { enforceAppCheck },
  async (request) => {
    try {
      return await storeWaitlistEmail({
        data: request.data,
        store: new FirestoreWaitlistStore(),
        nowMs: Date.now(),
      });
    } catch (error) {
      toHttpsError(error);
    }
  },
);
