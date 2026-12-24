const quizBtn = document.getElementById("quiz-btn") as HTMLButtonElement;
const inboxBtn = document.getElementById("inbox-btn") as HTMLButtonElement;
const statusEl = document.getElementById("status") as HTMLParagraphElement;
const brandCopy = document.getElementById("brand-copy") as HTMLParagraphElement;
const pairPanel = document.getElementById("pair-panel") as HTMLElement;
const pairCode = document.getElementById("pair-code") as HTMLInputElement;
const pairBtn = document.getElementById("pair-btn") as HTMLButtonElement;

function setStatus(message: string, kind: "ok" | "error" | "") {
  statusEl.textContent = message;
  statusEl.className = `status${kind ? ` ${kind}` : ""}`;
}

function refreshPairingUi() {
  chrome.runtime.sendMessage({ type: "pairing-status" }, (response) => {
    if (chrome.runtime.lastError || !response) {
      return;
    }
    if (!response.configured) {
      brandCopy.textContent = "Capture a selection and save it locally.";
      pairPanel.hidden = true;
      return;
    }
    if (response.paired) {
      brandCopy.textContent = "Paired. New highlights sync to Verso.";
      pairPanel.hidden = true;
      chrome.runtime.sendMessage({ type: "sync-captures" });
      return;
    }
    brandCopy.textContent = "Enter the code from the Verso app to pair.";
    pairPanel.hidden = false;
  });
}

quizBtn.addEventListener("click", () => {
  quizBtn.disabled = true;
  setStatus("Saving…", "");
  chrome.runtime.sendMessage({ type: "quiz-selection" }, (response) => {
    quizBtn.disabled = false;
    if (chrome.runtime.lastError) {
      setStatus(chrome.runtime.lastError.message ?? "Could not reach background.", "error");
      return;
    }
    if (!response?.ok) {
      setStatus(response?.message ?? "Nothing saved.", "error");
      return;
    }
    const ms = typeof response.elapsedMs === "number" ? ` (${Math.round(response.elapsedMs)} ms)` : "";
    setStatus(`Sent to Verso${ms}`, "ok");
  });
});

inboxBtn.addEventListener("click", () => {
  // Must stay in the popup click turn — sidePanel.open rejects after a
  // service-worker round trip because the user gesture is gone.
  void (async () => {
    try {
      const win = await chrome.windows.getCurrent();
      if (win.id == null) {
        setStatus("Could not open side panel.", "error");
        return;
      }
      await chrome.sidePanel.open({ windowId: win.id });
      window.close();
    } catch (error) {
      const message = error instanceof Error ? error.message : "Could not open side panel.";
      setStatus(message, "error");
    }
  })();
});

pairBtn.addEventListener("click", () => {
  pairBtn.disabled = true;
  setStatus("Pairing…", "");
  chrome.runtime.sendMessage({ type: "pair-with-code", code: pairCode.value }, (response) => {
    pairBtn.disabled = false;
    if (chrome.runtime.lastError) {
      setStatus(chrome.runtime.lastError.message ?? "Could not reach background.", "error");
      return;
    }
    if (!response?.ok) {
      setStatus(response?.message ?? "Could not pair.", "error");
      return;
    }
    setStatus("Paired with Verso", "ok");
    refreshPairingUi();
  });
});

refreshPairingUi();
