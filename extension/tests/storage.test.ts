import { describe, expect, it, beforeEach } from "vitest";
import { createExtensionCapture } from "../src/shared/capture";
import { CAPTURES_STORAGE_KEY, listCaptures, saveCapture } from "../src/shared/storage";

function memoryStorage() {
  const data = new Map<string, unknown>();
  return {
    async get(keys?: string | string[] | Record<string, unknown> | null) {
      const out: Record<string, unknown> = {};
      if (keys == null) {
        for (const [k, v] of data) {
          out[k] = v;
        }
        return out;
      }
      const list = typeof keys === "string" ? [keys] : Array.isArray(keys) ? keys : Object.keys(keys);
      for (const key of list) {
        if (data.has(key)) {
          out[key] = data.get(key);
        }
      }
      return out;
    },
    async set(items: Record<string, unknown>) {
      for (const [key, value] of Object.entries(items)) {
        data.set(key, value);
      }
    },
    _data: data,
  };
}

describe("saveCapture", () => {
  let storage: ReturnType<typeof memoryStorage>;

  beforeEach(() => {
    storage = memoryStorage();
  });

  it("stores captures under the verso key and prepends newest", async () => {
    const first = createExtensionCapture({ text: "First passage about tides." });
    const second = createExtensionCapture({ text: "Second passage about silt." });
    await saveCapture(first, storage);
    await saveCapture(second, storage);
    const listed = await listCaptures(storage);
    expect(listed.map((c) => c.id)).toEqual([second.id, first.id]);
    expect(storage._data.get(CAPTURES_STORAGE_KEY)).toHaveLength(2);
  });

  it("reports a sub-300ms write on the in-memory backend", async () => {
    const capture = createExtensionCapture({
      text: "The mangrove forest stores carbon in deep peat soils for centuries.",
      url: "https://example.com/article",
      title: "Mangrove peat",
    });
    const { elapsedMs } = await saveCapture(capture, storage);
    expect(elapsedMs).toBeLessThan(300);
  });
});
