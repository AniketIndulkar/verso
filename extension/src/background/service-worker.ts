import { currentPairedUid, pushCaptureIfPaired, pushUnsyncedCaptures, redeemPairingCode } from "../shared/cloud.js";
import { hasFirebaseConfig } from "../shared/firebaseConfig.js";
import { quizSelection } from "../shared/quiz.js";
import { readActiveTabSelection } from "../shared/selection.js";

const MENU_ID = "quiz-me-in-verso";

chrome.runtime.onInstalled.addListener(() => {
  chrome.contextMenus.removeAll(() => {
    chrome.contextMenus.create({
      id: MENU_ID,
      title: "Quiz me in Verso",
      contexts: ["selection"],
    });
  });
  void chrome.sidePanel.setPanelBehavior({ openPanelOnActionClick: false });
});

async function captureSelection(args: {
  text: string;
  url?: string | null;
  title?: string | null;
  tabId?: number;
}) {
  const paired = Boolean(await currentPairedUid().catch(() => null));
  const result = await quizSelection({ ...args, paired });
  if (result.ok && paired) {
    void pushCaptureIfPaired(result.capture);
  }
  return result;
}

chrome.contextMenus.onClicked.addListener(async (info, tab) => {
  if (info.menuItemId !== MENU_ID) {
    return;
  }
  const text = info.selectionText ?? "";
  await captureSelection({
    text,
    url: tab?.url ?? info.pageUrl ?? null,
    title: tab?.title ?? null,
    tabId: tab?.id,
  });
});

chrome.commands.onCommand.addListener(async (command) => {
  if (command !== "quiz-selection") {
    return;
  }
  const selection = await readActiveTabSelection();
  if (!selection) {
    return;
  }
  await captureSelection({
    text: selection.text,
    url: selection.url,
    title: selection.title,
    tabId: selection.tabId,
  });
});

chrome.runtime.onMessage.addListener((message, _sender, sendResponse) => {
  if (!message || typeof message !== "object") {
    return;
  }
  const type = (message as { type?: string }).type;
  if (type === "quiz-selection") {
    void (async () => {
      const selection = await readActiveTabSelection();
      if (!selection) {
        sendResponse({ ok: false, reason: "error", message: "No active tab." });
        return;
      }
      if (selection.restricted) {
        sendResponse({
          ok: false,
          reason: "restricted",
          message: "Verso cannot capture from this page.",
        });
        return;
      }
      const result = await captureSelection({
        text: selection.text,
        url: selection.url,
        title: selection.title,
        tabId: selection.tabId,
      });
      sendResponse(result);
    })();
    return true;
  }
  if (type === "pairing-status") {
    void (async () => {
      const configured = hasFirebaseConfig();
      const uid = configured ? await currentPairedUid().catch(() => null) : null;
      sendResponse({ configured, paired: Boolean(uid), uid });
    })();
    return true;
  }
  if (type === "pair-with-code") {
    void (async () => {
      try {
        const code = String((message as { code?: string }).code ?? "");
        const result = await redeemPairingCode(code);
        sendResponse({ ok: true, uid: result.uid });
      } catch (error) {
        const messageText = error instanceof Error ? error.message : "Could not pair.";
        sendResponse({ ok: false, message: messageText });
      }
    })();
    return true;
  }
  if (type === "sync-captures") {
    void (async () => {
      try {
        await pushUnsyncedCaptures();
        sendResponse({ ok: true });
      } catch (error) {
        const messageText = error instanceof Error ? error.message : "Could not sync.";
        sendResponse({ ok: false, message: messageText });
      }
    })();
    return true;
  }
});
