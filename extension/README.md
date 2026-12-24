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

When Firebase config is present, host permissions cover that project's Auth, Functions, and Firestore endpoints. Restricted pages such as `chrome://` cannot be captured.

## Build

```bash
npm ci
npm test
npm run build
```

Load unpacked from `extension/dist` in `chrome://extensions` (Developer mode).

Keyboard shortcut default: `Alt+Shift+V` (change under `chrome://extensions/shortcuts`).

Without `.env`, the extension stays local-only and hides pairing. Copy `.env.example` to `.env` and fill in your Firebase web config to pair with the phone. `.env` is gitignored. Pairing needs deployed `createPairingCode` and `redeemPairingCode` functions.

Chrome MV3 service workers must import Auth from `firebase/auth/web-extension`. App Check for extensions is optional: set `VITE_APPCHECK_RECAPTCHA_SITE_KEY` when you have a site key. If the extension cannot attest, document that gap for your project and keep pairing rate limits on the callable.
