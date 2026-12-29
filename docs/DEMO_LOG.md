# Demo log

## 29 December 2026
Share a screenshot or pick a photo and Verso reads the text on-device, then opens the capture sheet.
The Quiz clipboard tile opens an activity that reads the clipboard only while that screen is focused.
Document scan feeds the same OCR path, and passages over 700 words open on the strongest excerpt with Previous/Next.

## 28 December 2026
The landing page explains Verso, links to the privacy policy, and offers a waitlist form.
`joinWaitlist` stores an email once; clients cannot read or write waitlist docs.
Firebase Hosting is wired to `web/dist`. A custom domain is a separate hosting setup step.

## 27 December 2026
After a weak quiz result or from the capture sheet, Call tutor opens a grounded EXPLAIN_MISSED or EXPLAIN_PARAGRAPH call.
The call runs in a microphone foreground service with an ongoing notification and End, a 15-minute daily cap, and auto-end after 30 seconds of silence.
Usage is stored locally and, when signed in, mirrored through a callable; clients still cannot write usage docs.

## 24 December 2026
After a quiz with any score under 3, Call tutor asks for cloud consent, then opens a 5-minute voice call.
The tutor uses Gemini Live (`gemini-4-live`, with `gemini-3.8-live` fallback), a grounded base prompt, barge-in, and a live transcript.
Without `google-services.json` the app stays local-only; audio is never stored.

## 20 December 2026
The phone shows a 6-digit pairing code; the Chrome extension redeems it and signs in.
A highlight saved in the extension writes to the paired account and lands in the phone Inbox.
Without Firebase config both apps stay local-only, and security rules keep one user out of another user's captures.

## 17 December 2026
The quiz screen takes voice answers (on-device speech), editable transcripts, tap-to-choose, and I don't know.
Answers are graded 0–3 with GradeRules and a verbatim evidence quote; Result shows hit and missed points.
Choice and don't-know answers never call the model; On-device or Cloud chips stay on the question and result.

## 16 December 2026
Android generates three verified comprehension questions with choices from a captured passage.
Without google-services.json the app stays local-only and uses ML Kit GenAI Prompt on supported phones.
The capture sheet prefetches questions while open; Quiz now opens a preview tagged On-device.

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
