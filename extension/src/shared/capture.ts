/** Capture shape aligned with contracts/schemas/capture.json */

export type CaptureSourceType =
  | "PROCESS_TEXT"
  | "SHARE"
  | "URL"
  | "SCREENSHOT"
  | "CLIPBOARD"
  | "SCAN"
  | "PASTE"
  | "EXTENSION"
  | "IOS_SHARE";

export type CaptureState = "NEW" | "QUIZZED" | "DISMISSED";

export type CaptureSyncState = "LOCAL_ONLY" | "PENDING" | "SYNCED" | "CONFLICT";

export interface Capture {
  id: string;
  text: string;
  title?: string | null;
  url?: string | null;
  sourceType: CaptureSourceType;
  state: CaptureState;
  createdAt: number;
  updatedAt: number;
  syncState: CaptureSyncState;
}

export interface CaptureInput {
  text: string;
  url?: string | null;
  title?: string | null;
  createdAt?: number;
  paired?: boolean;
}

export function createCaptureId(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  return `cap-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

/** Build a Capture for extension selection saves (unpaired = LOCAL_ONLY). */
export function createExtensionCapture(input: CaptureInput): Capture {
  const text = input.text.trim();
  if (!text) {
    throw new Error("Capture text is empty");
  }
  const now = input.createdAt ?? Date.now();
  return {
    id: createCaptureId(),
    text,
    title: input.title ?? null,
    url: input.url ?? null,
    sourceType: "EXTENSION",
    state: "NEW",
    createdAt: now,
    updatedAt: now,
    syncState: input.paired ? "PENDING" : "LOCAL_ONLY",
  };
}

export function isRestrictedUrl(url: string | undefined | null): boolean {
  if (!url) {
    return false;
  }
  return /^(chrome|chrome-extension|edge|about|devtools|view-source):/i.test(url);
}
