# web

Landing page, waitlist form, and privacy policy.

```bash
cp .env.example .env
npm ci
npm test
npm run build
npm run preview
```

Fill `.env` with the Firebase web app for the project that hosts `joinWaitlist`. Without those values the page still loads, and the form says signup needs the Firebase project.

Firebase Hosting serves `web/dist`. Deploy with `npx firebase deploy --only hosting,functions,firestore:rules` after copying `.firebaserc.example` to `.firebaserc`.
