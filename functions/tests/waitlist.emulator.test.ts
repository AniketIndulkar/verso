import assert from "node:assert/strict";
import { after, before, describe, it } from "node:test";
import { deleteApp, initializeApp, type FirebaseApp } from "firebase/app";
import {
  connectFunctionsEmulator,
  getFunctions,
  httpsCallable,
} from "firebase/functions";

const projectId = process.env.GCLOUD_PROJECT || process.env.GCP_PROJECT || "demo-verso";
const region = process.env.VERSO_REGION || "us-central1";

describe("joinWaitlist callable", () => {
  let app: FirebaseApp;

  before(async () => {
    if (!process.env.FIRESTORE_EMULATOR_HOST) {
      throw new Error("Firestore emulator is required");
    }
    app = initializeApp(
      { projectId, apiKey: "demo-api-key", appId: "demo-web" },
      "web-waitlist",
    );
    const functions = getFunctions(app, region);
    connectFunctionsEmulator(functions, "127.0.0.1", 5001);
  });

  after(async () => {
    await deleteApp(app);
  });

  it("stores an email once without requiring sign-in", async () => {
    const functions = getFunctions(app, region);
    const join = httpsCallable(functions, "joinWaitlist");
    const first = await join({ email: "Waitlist@Example.com", platform: "web" });
    assert.equal((first.data as { stored?: boolean }).stored, true);
    const second = await join({ email: "waitlist@example.com", platform: "android" });
    assert.equal((second.data as { stored?: boolean }).stored, false);
    await assert.rejects(() => join({ email: "nope", platform: "web" }));
  });
});
