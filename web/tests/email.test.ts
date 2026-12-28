import { describe, expect, it } from "vitest";
import { normalizeEmail } from "../src/email";

describe("normalizeEmail", () => {
  it("accepts a trimmed address and rejects junk", () => {
    expect(normalizeEmail("  Reader@Example.COM ")).toBe("reader@example.com");
    expect(normalizeEmail("not-an-email")).toBeNull();
    expect(normalizeEmail("")).toBeNull();
  });
});
