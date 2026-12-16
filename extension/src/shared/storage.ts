import type { Capture } from "./capture.js";

export const CAPTURES_STORAGE_KEY = "verso.captures";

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

export async function listCaptures(storage: StorageArea = getLocalStorage()): Promise<Capture[]> {
  const result = await storage.get(CAPTURES_STORAGE_KEY);
  const raw = result[CAPTURES_STORAGE_KEY];
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw as Capture[];
}

/** Persist a capture. Returns elapsed milliseconds for the storage write. */
export async function saveCapture(
  capture: Capture,
  storage: StorageArea = getLocalStorage(),
): Promise<{ capture: Capture; elapsedMs: number }> {
  const started = performance.now();
  const existing = await listCaptures(storage);
  const next = [capture, ...existing.filter((item) => item.id !== capture.id)];
  await storage.set({ [CAPTURES_STORAGE_KEY]: next });
  const elapsedMs = performance.now() - started;
  return { capture, elapsedMs };
}
