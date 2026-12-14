const quizBtn = document.getElementById("quiz-btn") as HTMLButtonElement;
const inboxBtn = document.getElementById("inbox-btn") as HTMLButtonElement;
const statusEl = document.getElementById("status") as HTMLParagraphElement;

function setStatus(message: string, kind: "ok" | "error" | "") {
  statusEl.textContent = message;
  statusEl.className = `status${kind ? ` ${kind}` : ""}`;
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
