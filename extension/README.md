# extension

Chrome extension (Manifest V3). Without `extension/.env` it stores captures on the machine only.

## Permissions

| Permission | Why |
|---|---|
| `contextMenus` | Adds **Quiz me in Verso** on selected text. |
| `storage` | Saves captures in `chrome.storage.local` (works unpaired). |
| `activeTab` | Temporary access to the current tab when you use the popup, context menu, or keyboard shortcut. No broad host permissions. |
| `sidePanel` | Lists saved captures and their sync state. |
| `scripting` | Reads the page selection and shows the **Sent to Verso** toast on the active tab. Used only with `activeTab` on user gesture. |

There are no host permissions. Restricted pages such as `chrome://` cannot be captured.

## Build

```bash
npm ci
npm test
npm run build
```

Load unpacked from `extension/dist` in `chrome://extensions` (Developer mode).

Keyboard shortcut default: `Alt+Shift+V` (change under `chrome://extensions/shortcuts`).

Copy `.env.example` to `.env` only when you add Firebase pairing later. `.env` is gitignored.
