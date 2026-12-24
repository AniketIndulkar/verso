export const PAIRING_STATE_KEY = "verso.pairing";

export type PairingState = {
  paired: boolean;
  uid?: string;
};

export function isSixDigitCode(code: string): boolean {
  return /^\d{6}$/.test(code.trim());
}

type StorageArea = {
  get: (keys?: string | string[] | Record<string, unknown> | null) => Promise<Record<string, unknown>>;
  set: (items: Record<string, unknown>) => Promise<void>;
};

function getLocalStorage(): StorageArea {
  if (typeof chrome === "undefined" || !chrome.storage?.local) {
    throw new Error("chrome.storage.local is unavailable");
  }
  return chrome.storage.local as unknown as StorageArea;
}

export async function readPairingState(
  storage: StorageArea = getLocalStorage(),
): Promise<PairingState> {
  const result = await storage.get(PAIRING_STATE_KEY);
  const raw = result[PAIRING_STATE_KEY];
  if (!raw || typeof raw !== "object") {
    return { paired: false };
  }
  const state = raw as PairingState;
  return { paired: Boolean(state.paired), uid: state.uid };
}

export async function writePairingState(
  state: PairingState,
  storage: StorageArea = getLocalStorage(),
): Promise<void> {
  await storage.set({ [PAIRING_STATE_KEY]: state });
}
