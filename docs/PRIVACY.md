# Privacy

This is a template. Someone who runs their own copy is responsible for the data in that copy.

- Default: nothing leaves the device. Capture, OCR, speech recognition, questions, and grading run on-device where the device supports it.
- Opt-in 1, Sync (pairing or sign-in): captured text, questions, answers, grades, and cards are stored in Firestore under your account. Not end-to-end encrypted. Delete any time.
- Opt-in 2, Cloud fallback for quizzes: the passage and answers are sent to Gemini via Firebase AI Logic when the device cannot run the model.
- Opt-in 3, Tutor calls: voice and the passage are streamed to the Gemini Live API. Audio is not stored by the app. The transcript stays on the device.
- Waitlist: email only.
- No ads and no analytics SDKs in v1.
