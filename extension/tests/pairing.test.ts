import { describe, expect, it } from "vitest";
import { createExtensionCapture } from "../src/shared/capture";
import { hasFirebaseConfig, readFirebaseConfig } from "../src/shared/firebaseConfig";
import { isSixDigitCode } from "../src/shared/pairing";

describe("pairing helpers", () => {
  it("accepts only 6-digit codes", () => {
    expect(isSixDigitCode("123456")).toBe(true);
    expect(isSixDigitCode("12 3456")).toBe(false);
    expect(isSixDigitCode("12345")).toBe(false);
  });

  it("treats a missing Vite Firebase config as local-only", () => {
    expect(readFirebaseConfig()).toBeNull();
    expect(hasFirebaseConfig()).toBe(false);
  });

  it("marks paired extension captures as pending", () => {
    const capture = createExtensionCapture({
      text: "Highlight on the laptop.",
      paired: true,
    });
    expect(capture.syncState).toBe("PENDING");
  });
});
