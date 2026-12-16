import { isRestrictedUrl } from "./capture.js";

export interface PageSelection {
  text: string;
  url: string | null;
  title: string | null;
  tabId?: number;
  restricted: boolean;
}

export async function readActiveTabSelection(): Promise<PageSelection | null> {
  const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
  if (!tab?.id) {
    return null;
  }
  const url = tab.url ?? null;
  if (isRestrictedUrl(url)) {
    return {
      text: "",
      url,
      title: tab.title ?? null,
      tabId: tab.id,
      restricted: true,
    };
  }

  const results = await chrome.scripting.executeScript({
    target: { tabId: tab.id },
    func: () => {
      const selection = window.getSelection()?.toString() ?? "";
      return {
        text: selection,
        title: document.title || null,
        url: location.href,
      };
    },
  });

  const payload = results[0]?.result;
  if (!payload) {
    return {
      text: "",
      url,
      title: tab.title ?? null,
      tabId: tab.id,
      restricted: false,
    };
  }
  return {
    text: payload.text ?? "",
    url: payload.url ?? url,
    title: payload.title ?? tab.title ?? null,
    tabId: tab.id,
    restricted: false,
  };
}
