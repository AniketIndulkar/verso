import type { Capture } from "../shared/capture.js";
import { listCaptures, CAPTURES_STORAGE_KEY } from "../shared/storage.js";

const listEl = document.getElementById("list") as HTMLUListElement;
const emptyEl = document.getElementById("empty") as HTMLParagraphElement;
const syncCopy = document.getElementById("sync-copy") as HTMLParagraphElement;

chrome.runtime.sendMessage({ type: "pairing-status" }, (response) => {
  if (!response) return;
  if (!response.configured) {
    syncCopy.textContent = "Local captures. Add Firebase config to pair with a phone.";
    return;
  }
  syncCopy.textContent = response.paired
    ? "Paired captures sync to Verso on your phone."
    : "Unpaired. Open the popup and enter the code from the phone.";
});

function formatWhen(ms: number): string {
  try {
    return new Intl.DateTimeFormat(undefined, {
      dateStyle: "medium",
      timeStyle: "short",
    }).format(new Date(ms));
  } catch {
    return new Date(ms).toISOString();
  }
}

function excerpt(text: string, max = 180): string {
  const trimmed = text.trim().replace(/\s+/g, " ");
  if (trimmed.length <= max) {
    return trimmed;
  }
  return `${trimmed.slice(0, max - 1)}…`;
}

function render(captures: Capture[]) {
  listEl.replaceChildren();
  emptyEl.hidden = captures.length > 0;
  for (const capture of captures) {
    const li = document.createElement("li");
    li.className = "item";

    const meta = document.createElement("div");
    meta.className = "meta";
    const chip = document.createElement("span");
    chip.className = "chip";
    chip.textContent = capture.syncState.replaceAll("_", " ");
    const when = document.createElement("span");
    when.textContent = formatWhen(capture.createdAt);
    meta.append(chip, when);

    if (capture.title) {
      const title = document.createElement("p");
      title.className = "title";
      title.textContent = capture.title;
      li.append(meta, title);
    } else {
      li.append(meta);
    }

    const body = document.createElement("p");
    body.className = "excerpt";
    body.textContent = excerpt(capture.text);
    li.append(body);

    if (capture.url) {
      const url = document.createElement("p");
      url.className = "url";
      url.textContent = capture.url;
      li.append(url);
    }

    listEl.append(li);
  }
}

async function refresh() {
  const captures = await listCaptures();
  render(captures);
}

void refresh();

chrome.storage.onChanged.addListener((changes, area) => {
  if (area !== "local") {
    return;
  }
  if (CAPTURES_STORAGE_KEY in changes) {
    void refresh();
  }
});
