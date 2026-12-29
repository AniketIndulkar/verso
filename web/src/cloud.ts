import { initializeApp, type FirebaseApp } from "firebase/app";
import {
  connectFunctionsEmulator,
  getFunctions,
  httpsCallable,
  type Functions,
} from "firebase/functions";
import { initializeAppCheck, ReCaptchaV3Provider } from "firebase/app-check";

export type WaitlistConfig = {
  apiKey: string;
  authDomain: string;
  projectId: string;
  appId: string;
  region: string;
  recaptchaSiteKey: string;
  useEmulator: boolean;
};

export function readConfig(): WaitlistConfig | null {
  const apiKey = import.meta.env.VITE_FIREBASE_API_KEY?.trim() ?? "";
  const projectId = import.meta.env.VITE_FIREBASE_PROJECT_ID?.trim() ?? "";
  const appId = import.meta.env.VITE_FIREBASE_APP_ID?.trim() ?? "";
  if (!apiKey || !projectId || !appId || projectId === "your-firebase-project-id") {
    return null;
  }
  return {
    apiKey,
    authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN?.trim() || `${projectId}.firebaseapp.com`,
    projectId,
    appId,
    region: import.meta.env.VITE_FUNCTIONS_REGION?.trim() || "us-central1",
    recaptchaSiteKey: import.meta.env.VITE_APPCHECK_RECAPTCHA_SITE_KEY?.trim() ?? "",
    useEmulator: import.meta.env.VITE_USE_EMULATOR === "true",
  };
}

let functionsClient: Functions | null = null;

function client(config: WaitlistConfig): Functions {
  if (functionsClient) return functionsClient;
  const app: FirebaseApp = initializeApp({
    apiKey: config.apiKey,
    authDomain: config.authDomain,
    projectId: config.projectId,
    appId: config.appId,
  });
  if (config.recaptchaSiteKey) {
    initializeAppCheck(app, {
      provider: new ReCaptchaV3Provider(config.recaptchaSiteKey),
      isTokenAutoRefreshEnabled: true,
    });
  }
  const functions = getFunctions(app, config.region);
  if (config.useEmulator) {
    connectFunctionsEmulator(functions, "127.0.0.1", 5001);
  }
  functionsClient = functions;
  return functions;
}

export async function submitWaitlist(
  config: WaitlistConfig,
  email: string,
  platform: string,
): Promise<{ stored: boolean }> {
  const join = httpsCallable(client(config), "joinWaitlist");
  const result = await join({ email, platform });
  const data = result.data as { stored?: boolean };
  return { stored: Boolean(data.stored) };
}
