# functions

Cloud Functions for Firebase (TypeScript): pairing, and later account deletion, tutor-usage limits, and a kill switch.

`createPairingCode` requires a signed-in user, returns a 6-digit code, and expires it after 10 minutes. `redeemPairingCode` is rate-limited, single-use, and returns a custom token. App Check is enforced on deployed callables; the emulator skips enforcement.

Copy `.env.example` to `.env` when you deploy. Do not commit `.env` or service-account keys.

The Functions service account needs the Service Account Token Creator role so pairing can mint custom tokens.

```bash
npm ci
npm test
npm run build
# Rules and pairing, with emulators:
npx firebase emulators:exec --only auth,firestore,functions --project demo-verso "npm run test:emulator"
```

