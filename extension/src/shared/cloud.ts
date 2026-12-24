import { initializeApp, getApps, type FirebaseApp } from "firebase/app";
import { getAuth, signInWithCustomToken, type Auth } from "firebase/auth/web-extension";
import { doc, getFirestore, setDoc, type Firestore } from "firebase/firestore";
import { getFunctions, httpsCallable, type Functions } from "firebase/functions";
import type { Capture } from "./capture.js";
import { readFirebaseConfig, type VersoFirebaseConfig } from "./firebaseConfig.js";
import { isSixDigitCode, writePairingState } from "./pairing.js";
import { listCaptures, saveCapture } from "./storage.js";

type CloudHandles = {
  app: FirebaseApp;
  auth: Auth;
  db: Firestore;
  functions: Functions;
  config: VersoFirebaseConfig;
};

let handles: CloudHandles | null = null;

export function getCloudHandles(): CloudHandles | null {
  const config = readFirebaseConfig();
  if (!config) {
    return null;
  }
  if (handles) {
    return handles;
  }
  const app = getApps()[0] ?? initializeApp({
    apiKey: config.apiKey,
    authDomain: config.authDomain,
    projectId: config.projectId,
    appId: config.appId,
    storageBucket: config.storageBucket,
  });
  handles = {
    app,
    auth: getAuth(app),
    db: getFirestore(app),
    functions: getFunctions(app, config.functionsRegion),
    config,
  };
  return handles;
}

export async function currentPairedUid(): Promise<string | null> {
  const cloud = getCloudHandles();
  if (!cloud) return null;
  await cloud.auth.authStateReady();
  return cloud.auth.currentUser?.uid ?? null;
}

export async function redeemPairingCode(code: string): Promise<{ uid: string }> {
  const trimmed = code.trim();
  if (!isSixDigitCode(trimmed)) {
    throw new Error("Enter the 6-digit code from the phone.");
  }
  const cloud = getCloudHandles();
  if (!cloud) {
    throw new Error("Add your Firebase config to pair this extension.");
  }
  const redeem = httpsCallable(cloud.functions, "redeemPairingCode");
  const result = await redeem({ code: trimmed });
  const token = (result.data as { customToken?: string } | undefined)?.customToken;
  if (!token) {
    throw new Error("Pairing did not return a sign-in token.");
  }
  const cred = await signInWithCustomToken(cloud.auth, token);
  await writePairingState({ paired: true, uid: cred.user.uid });
  await pushUnsyncedCaptures();
  return { uid: cred.user.uid };
}

export async function pushCaptureIfPaired(capture: Capture): Promise<Capture> {
  const uid = await currentPairedUid();
  if (!uid) {
    return capture;
  }
  const cloud = getCloudHandles();
  if (!cloud) {
    return capture;
  }
  const pending: Capture = { ...capture, syncState: "PENDING", updatedAt: Date.now() };
  await saveCapture(pending);
  try {
    await setDoc(doc(cloud.db, "users", uid, "captures", capture.id), {
      id: capture.id,
      text: capture.text,
      title: capture.title ?? null,
      url: capture.url ?? null,
      sourceType: capture.sourceType,
      state: capture.state,
      createdAt: capture.createdAt,
      updatedAt: pending.updatedAt,
      syncState: "SYNCED",
    });
    const synced: Capture = { ...pending, syncState: "SYNCED" };
    await saveCapture(synced);
    return synced;
  } catch {
    return pending;
  }
}

export async function pushUnsyncedCaptures(): Promise<void> {
  const uid = await currentPairedUid();
  if (!uid) return;
  const captures = await listCaptures();
  for (const capture of captures) {
    if (capture.syncState === "SYNCED") continue;
    await pushCaptureIfPaired(capture);
  }
}
