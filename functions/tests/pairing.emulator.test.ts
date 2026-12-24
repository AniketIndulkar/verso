import assert from "node:assert/strict";
import { after, before, describe, it } from "node:test";
import { deleteApp, initializeApp, type FirebaseApp } from "firebase/app";
import {
  connectAuthEmulator,
  getAuth,
  signInAnonymously,
  signInWithCustomToken,
} from "firebase/auth";
import {
  connectFunctionsEmulator,
  getFunctions,
  httpsCallable,
} from "firebase/functions";
import {
  connectFirestoreEmulator,
  doc,
  getDoc,
  getFirestore,
  setDoc,
} from "firebase/firestore";

const projectId = process.env.GCLOUD_PROJECT || process.env.GCP_PROJECT || "demo-verso";
const region = process.env.VERSO_REGION || "us-central1";

describe("pairing callables", () => {
  let phone: FirebaseApp;

  before(async () => {
    if (!process.env.FIRESTORE_EMULATOR_HOST || !process.env.FIREBASE_AUTH_EMULATOR_HOST) {
      throw new Error("Auth and Firestore emulators are required");
    }
    phone = initializeApp(
      { projectId, apiKey: "demo-api-key", appId: "demo-phone" },
      "phone",
    );
    const auth = getAuth(phone);
    connectAuthEmulator(auth, "http://127.0.0.1:9099", { disableWarnings: true });
    const functions = getFunctions(phone, region);
    connectFunctionsEmulator(functions, "127.0.0.1", 5001);
    const db = getFirestore(phone);
    connectFirestoreEmulator(db, "127.0.0.1", 8080);
    await signInAnonymously(auth);
  });

  after(async () => {
    await deleteApp(phone);
  });

  it("creates a code on the phone and lets the extension redeem it", async () => {
    const functions = getFunctions(phone, region);
    const create = httpsCallable(functions, "createPairingCode");
    const created = await create({});
    const data = created.data as { code?: string; expiresAt?: number };
    assert.match(String(data.code), /^\d{6}$/);
    assert.equal(typeof data.expiresAt, "number");

    const extension = initializeApp(
      { projectId, apiKey: "demo-api-key", appId: "demo-extension" },
      "extension",
    );
    const extAuth = getAuth(extension);
    connectAuthEmulator(extAuth, "http://127.0.0.1:9099", { disableWarnings: true });
    const extFunctions = getFunctions(extension, region);
    connectFunctionsEmulator(extFunctions, "127.0.0.1", 5001);
    const extDb = getFirestore(extension);
    connectFirestoreEmulator(extDb, "127.0.0.1", 8080);

    const redeem = httpsCallable(extFunctions, "redeemPairingCode");
    const redeemed = await redeem({ code: data.code });
    const token = (redeemed.data as { customToken?: string }).customToken;
    assert.equal(typeof token, "string");
    const signed = await signInWithCustomToken(extAuth, token!);
    const phoneUid = getAuth(phone).currentUser?.uid;
    assert.equal(signed.user.uid, phoneUid);

    await setDoc(doc(extDb, "users", signed.user.uid, "captures", "from-laptop"), {
      id: "from-laptop",
      text: "Highlight on the laptop.",
      sourceType: "EXTENSION",
      state: "NEW",
      createdAt: 10,
      updatedAt: 10,
      syncState: "SYNCED",
    });
    const pulled = await getDoc(doc(getFirestore(phone), "users", phoneUid!, "captures", "from-laptop"));
    assert.equal(pulled.exists(), true);
    assert.equal(pulled.data()?.text, "Highlight on the laptop.");

    await assert.rejects(() => redeem({ code: data.code }));
    await deleteApp(extension);
  });
});
