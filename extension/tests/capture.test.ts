import { readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { describe, expect, it } from "vitest";
import Ajv from "ajv";
import {
  createExtensionCapture,
  isRestrictedUrl,
  type Capture,
} from "../src/shared/capture";

const contractsRoot = resolve(dirname(fileURLToPath(import.meta.url)), "../../contracts");
const schema = JSON.parse(
  readFileSync(resolve(contractsRoot, "schemas/capture.json"), "utf8"),
);
const fixture = JSON.parse(
  readFileSync(resolve(contractsRoot, "fixtures/capture.valid.json"), "utf8"),
) as Capture;

const ajv = new Ajv({ allErrors: true, strict: false });
const validate = ajv.compile(schema);

describe("capture contract", () => {
  it("accepts the shared capture fixture", () => {
    expect(validate(fixture)).toBe(true);
  });

  it("builds an EXTENSION capture that matches the schema", () => {
    const capture = createExtensionCapture({
      text: fixture.text,
      title: "Mangrove peat",
      url: "https://example.com/mangrove",
      createdAt: 1765756800000,
    });
    expect(capture.sourceType).toBe("EXTENSION");
    expect(capture.syncState).toBe("LOCAL_ONLY");
    expect(capture.state).toBe("NEW");
    expect(capture.text).toBe(fixture.text);
    expect(capture.createdAt).toBe(1765756800000);
    expect(capture.updatedAt).toBe(1765756800000);
    expect(validate(capture)).toBe(true);
  });

  it("rejects empty text", () => {
    expect(() => createExtensionCapture({ text: "   " })).toThrow(/empty/i);
  });
});

describe("restricted URLs", () => {
  it("flags chrome and similar pages", () => {
    expect(isRestrictedUrl("chrome://extensions")).toBe(true);
    expect(isRestrictedUrl("chrome-extension://abc/popup.html")).toBe(true);
    expect(isRestrictedUrl("about:blank")).toBe(true);
    expect(isRestrictedUrl("https://example.com")).toBe(false);
    expect(isRestrictedUrl(null)).toBe(false);
  });
});
