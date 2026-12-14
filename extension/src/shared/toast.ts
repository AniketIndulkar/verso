const TOAST_ID = "verso-sent-toast";

/** Inject a short-lived confirmation into the active page (activeTab + scripting). */
export async function showSentToast(tabId: number): Promise<void> {
  if (typeof chrome === "undefined" || !chrome.scripting?.executeScript) {
    return;
  }
  try {
    await chrome.scripting.executeScript({
      target: { tabId },
      func: (toastId: string) => {
        const existing = document.getElementById(toastId);
        if (existing) {
          existing.remove();
        }
        const el = document.createElement("div");
        el.id = toastId;
        el.textContent = "Sent to Verso";
        el.setAttribute("role", "status");
        Object.assign(el.style, {
          position: "fixed",
          zIndex: "2147483647",
          left: "50%",
          bottom: "28px",
          transform: "translateX(-50%)",
          background: "#1a1a1a",
          color: "#f5f5f5",
          fontFamily: "system-ui, sans-serif",
          fontSize: "14px",
          fontWeight: "600",
          letterSpacing: "0.01em",
          padding: "10px 16px",
          borderRadius: "8px",
          boxShadow: "0 8px 24px rgba(0,0,0,0.28)",
          opacity: "0",
          transition: "opacity 120ms ease",
          pointerEvents: "none",
        });
        document.documentElement.appendChild(el);
        requestAnimationFrame(() => {
          el.style.opacity = "1";
        });
        window.setTimeout(() => {
          el.style.opacity = "0";
          window.setTimeout(() => el.remove(), 160);
        }, 1600);
      },
      args: [TOAST_ID],
    });
  } catch {
    // Restricted pages (chrome://) or missing activeTab grant — capture still saved.
  }
}
