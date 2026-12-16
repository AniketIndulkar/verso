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

chrome.contextMenus.onClicked.addListener(async (info, tab) => {
  if (info.menuItemId !== MENU_ID) {
    return;
  }
  const text = info.selectionText ?? "";
  await quizSelection({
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
  await quizSelection({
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
      const result = await quizSelection({
        text: selection.text,
        url: selection.url,
        title: selection.title,
        tabId: selection.tabId,
      });
      sendResponse(result);
    })();
    return true;
  }
});
