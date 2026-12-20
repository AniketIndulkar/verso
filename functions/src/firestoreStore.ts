import { getFirestore } from "firebase-admin/firestore";
import type { AttemptWindow, PairingRecord, PairingStore } from "./pairing.js";

export class FirestorePairingStore implements PairingStore {
  constructor(private readonly db = getFirestore()) {}

  async get(code: string): Promise<PairingRecord | null> {
    const snap = await this.db.collection("pairingCodes").doc(code).get();
    if (!snap.exists) return null;
    const data = snap.data() ?? {};
    return {
      uid: String(data.uid ?? ""),
      expiresAtMs: Number(data.expiresAtMs ?? 0),
      used: Boolean(data.used),
    };
  }

  async put(code: string, record: PairingRecord): Promise<void> {
    await this.db.collection("pairingCodes").doc(code).set(record);
  }

  async consume(code: string): Promise<boolean> {
    const ref = this.db.collection("pairingCodes").doc(code);
    return this.db.runTransaction(async (tx) => {
      const snap = await tx.get(ref);
      if (!snap.exists) return false;
      const data = snap.data() ?? {};
      if (data.used) return false;
      tx.update(ref, { used: true });
      return true;
    });
  }

  async invalidateUnusedForUid(uid: string): Promise<void> {
    const snap = await this.db
      .collection("pairingCodes")
      .where("uid", "==", uid)
      .where("used", "==", false)
      .get();
    const batch = this.db.batch();
    for (const doc of snap.docs) {
      batch.update(doc.ref, { used: true });
    }
    if (!snap.empty) {
      await batch.commit();
    }
  }

  async getAttempts(key: string): Promise<AttemptWindow | null> {
    const snap = await this.db.collection("pairingAttempts").doc(key).get();
    if (!snap.exists) return null;
    const data = snap.data() ?? {};
    return {
      count: Number(data.count ?? 0),
      windowStartMs: Number(data.windowStartMs ?? 0),
    };
  }

  async setAttempts(key: string, value: AttemptWindow): Promise<void> {
    await this.db.collection("pairingAttempts").doc(key).set(value);
  }
}
