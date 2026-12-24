import { createExtensionCapture, isRestrictedUrl, type Capture } from "./capture.js";
import { saveCapture } from "./storage.js";
import { showSentToast } from "./toast.js";

export interface QuizSelectionArgs {
  text: string;
  url?: string | null;
  title?: string | null;
  tabId?: number;
  paired?: boolean;
}

export interface QuizSelectionResult {
  ok: true;
  capture: Capture;
  elapsedMs: number;
}

export interface QuizSelectionError {
  ok: false;
  reason: "empty" | "restricted" | "error";
  message: string;
}

export async function quizSelection(
  args: QuizSelectionArgs,
): Promise<QuizSelectionResult | QuizSelectionError> {
  const text = (args.text ?? "").trim();
  if (!text) {
    return { ok: false, reason: "empty", message: "Select some text first." };
  }
  if (isRestrictedUrl(args.url)) {
    return {
      ok: false,
      reason: "restricted",
      message: "Verso cannot capture from this page.",
    };
  }

  try {
    const capture = createExtensionCapture({
      text,
      url: args.url ?? null,
      title: args.title ?? null,
      paired: Boolean(args.paired),
    });
    const { elapsedMs } = await saveCapture(capture);
    if (typeof args.tabId === "number") {
      await showSentToast(args.tabId);
    }
    return { ok: true, capture, elapsedMs };
  } catch (error) {
    const message = error instanceof Error ? error.message : "Could not save capture.";
    return { ok: false, reason: "error", message };
  }
}
