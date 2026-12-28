import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { after, before, describe, it } from "node:test";
import { deleteApp, initializeApp, type FirebaseApp } from "firebase/app";
import {
  connectAuthEmulator,
  createUserWithEmailAndPassword,
  getAuth,
  signInAnonymously,
} from "firebase/auth";
import {
  connectFirestoreEmulator,
  doc,
  getDoc,
  getFirestore,
  setDoc,
} from "firebase/firestore";

const projectId = process.env.GCLOUD_PROJECT || process.env.GCP_PROJECT || "demo-verso";
const rulesPath = resolve(process.cwd(), "../firestore.rules");

type Client = {
  app: FirebaseApp;
  uid: string;
};

async function signedInClient(name: string): Promise<Client> {
  const app = initializeApp(
    { projectId, apiKey: "demo-api-key", appId: `demo-${name}` },
    name,
  );
  const auth = getAuth(app);
  connectAuthEmulator(auth, "http://127.0.0.1:9099", { disableWarnings: true });
  const db = getFirestore(app);
  connectFirestoreEmulator(db, "127.0.0.1", 8080);
  const cred = await signInAnonymously(auth);
  return { app, uid: cred.user.uid };
}

describe("firestore rules", () => {
  let userA: Client;
  let userB: Client;

  before(async () => {
    if (!process.env.FIRESTORE_EMULATOR_HOST) {
      throw new Error("FIRESTORE_EMULATOR_HOST is required for rules tests");
    }
    // Fail fast if the checked-in rules file is missing.
    readFileSync(rulesPath, "utf8");
    userA = await signedInClient("user-a");
    userB = await signedInClient("user-b");
  });

  after(async () => {
    await deleteApp(userA.app);
    await deleteApp(userB.app);
  });

  it("lets a user write and read only their own captures", async () => {
    const dbA = getFirestore(userA.app);
    const captureRef = doc(dbA, "users", userA.uid, "captures", "cap-1");
    await setDoc(captureRef, {
      id: "cap-1",
      text: "Mangroves store carbon.",
      sourceType: "EXTENSION",
      state: "NEW",
      createdAt: 1,
      updatedAt: 1,
      syncState: "SYNCED",
    });
    const mine = await getDoc(captureRef);
    assert.equal(mine.exists(), true);

    const dbB = getFirestore(userB.app);
    await assert.rejects(() => getDoc(doc(dbB, "users", userA.uid, "captures", "cap-1")));
    await assert.rejects(() =>
      setDoc(doc(dbB, "users", userA.uid, "captures", "cap-2"), {
        id: "cap-2",
        text: "Should not write.",
        sourceType: "EXTENSION",
        state: "NEW",
        createdAt: 1,
        updatedAt: 1,
        syncState: "SYNCED",
      }),
    );
  });

  it("denies client access to pairing codes", async () => {
    const dbA = getFirestore(userA.app);
    await assert.rejects(() => getDoc(doc(dbA, "pairingCodes", "000042")));
    await assert.rejects(() =>
      setDoc(doc(dbA, "pairingCodes", "000042"), { uid: userA.uid, used: false }),
    );
  });

  it("lets signed-in clients read config and denies writes", async () => {
    const dbA = getFirestore(userA.app);
    const snap = await getDoc(doc(dbA, "config", "flags"));
    assert.equal(snap.exists(), false);
    await assert.rejects(() => setDoc(doc(dbA, "config", "flags"), { killSwitch: true }));
  });

  it("denies client access to waitlist docs", async () => {
    const dbA = getFirestore(userA.app);
    await assert.rejects(() => getDoc(doc(dbA, "waitlist", "abc")));
    await assert.rejects(() =>
      setDoc(doc(dbA, "waitlist", "abc"), { email: "reader@example.com", platform: "web" }),
    );
  });

  it("denies client writes to usage docs", async () => {
    const dbA = getFirestore(userA.app);
    await assert.rejects(() =>
      setDoc(doc(dbA, "users", userA.uid, "usage", "2026-12-20"), { seconds: 0 }),
    );
  });

  it("still isolates users after email signup", async () => {
    const app = initializeApp(
      { projectId, apiKey: "demo-api-key", appId: "demo-email" },
      "email-user",
    );
    const auth = getAuth(app);
    connectAuthEmulator(auth, "http://127.0.0.1:9099", { disableWarnings: true });
    const db = getFirestore(app);
    connectFirestoreEmulator(db, "127.0.0.1", 8080);
    const cred = await createUserWithEmailAndPassword(
      auth,
      "reader@example.com",
      "correct-horse",
    );
    await setDoc(doc(db, "users", cred.user.uid, "captures", "own"), {
      id: "own",
      text: "Own capture.",
      sourceType: "PASTE",
      state: "NEW",
      createdAt: 2,
      updatedAt: 2,
      syncState: "SYNCED",
    });
    await assert.rejects(() => getDoc(doc(db, "users", userA.uid, "captures", "cap-1")));
    await deleteApp(app);
  });
});
