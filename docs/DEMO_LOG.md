# Demo log

## 14 December 2026
The Chrome extension builds with Vite and TypeScript and loads unpacked from `extension/dist`.
Selecting text and choosing Quiz me in Verso saves a local capture and shows a Sent to Verso toast.
The side panel lists captures with sync state `LOCAL_ONLY` while unpaired.

## 13 December 2026
The shared Compose shell, contracts, and grading rules compile for Android.
QuoteVerifier and GradeRules pass the shared JSON fixtures used by the TypeScript tests.
The iOS Xcode project hosts the shared framework; building that app still needs Xcode on a Mac.

## 14 December 2026
Android exposes a translucent capture sheet via PROCESS_TEXT ("Quiz me") and share text/URL intents.
Room stores Capture and Passage locally; the shared Inbox lists saved captures.
Passages over 700 words open with a paragraph-boundary excerpt and Previous/Next controls.
