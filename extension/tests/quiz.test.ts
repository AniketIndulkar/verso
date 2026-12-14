import { beforeEach, describe, expect, it, vi } from "vitest";

const saveCapture = vi.fn(async (capture: unknown) => ({ capture, elapsedMs: 1 }));
const showSentToast = vi.fn(async (_tabId: number) => undefined);

vi.mock("../src/shared/storage", () => ({
  saveCapture: (capture: unknown) => saveCapture(capture),
}));

vi.mock("../src/shared/toast", () => ({
  showSentToast: (tabId: number) => showSentToast(tabId),
}));


import { quizSelection } from "../src/shared/quiz";

describe("quizSelection", () => {
  beforeEach(() => {
    saveCapture.mockClear();
    showSentToast.mockClear();
  });

  it("saves selection and shows toast when a tab id is present", async () => {
    const result = await quizSelection({
      text: "Aerial roots slow the tide, so silt settles.",
      url: "https://example.com/post",
      title: "Example",
      tabId: 7,
    });
    expect(result.ok).toBe(true);
    if (result.ok) {
      expect(result.capture.sourceType).toBe("EXTENSION");
      expect(result.capture.syncState).toBe("LOCAL_ONLY");
    }
    expect(saveCapture).toHaveBeenCalledOnce();
    expect(showSentToast).toHaveBeenCalledWith(7);
  });

  it("refuses empty and restricted pages", async () => {
    await expect(quizSelection({ text: "  " })).resolves.toMatchObject({
      ok: false,
      reason: "empty",
    });
    await expect(
      quizSelection({ text: "hello", url: "chrome://settings" }),
    ).resolves.toMatchObject({ ok: false, reason: "restricted" });
    expect(saveCapture).not.toHaveBeenCalled();
  });
});
