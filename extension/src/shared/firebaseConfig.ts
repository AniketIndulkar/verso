export type VersoFirebaseConfig = {
  apiKey: string;
  authDomain: string;
  projectId: string;
  appId: string;
  storageBucket?: string;
  functionsRegion: string;
  appCheckSiteKey?: string;
};

function readEnv(name: string): string {
  const value = (import.meta.env as Record<string, string | undefined>)[name];
  return typeof value === "string" ? value.trim() : "";
}

export function readFirebaseConfig(): VersoFirebaseConfig | null {
  const apiKey = readEnv("VITE_FIREBASE_API_KEY");
  const authDomain = readEnv("VITE_FIREBASE_AUTH_DOMAIN");
  const projectId = readEnv("VITE_FIREBASE_PROJECT_ID");
  const appId = readEnv("VITE_FIREBASE_APP_ID");
  if (!apiKey || !projectId || !appId) {
    return null;
  }
  if (apiKey === "REPLACE_ME" || projectId.startsWith("your-firebase")) {
    return null;
  }
  const storageBucket = readEnv("VITE_FIREBASE_STORAGE_BUCKET");
  const functionsRegion = readEnv("VITE_FUNCTIONS_REGION") || "us-central1";
  const appCheckSiteKey = readEnv("VITE_APPCHECK_RECAPTCHA_SITE_KEY");
  return {
    apiKey,
    authDomain: authDomain || `${projectId}.firebaseapp.com`,
    projectId,
    appId,
    storageBucket: storageBucket || undefined,
    functionsRegion,
    appCheckSiteKey: appCheckSiteKey || undefined,
  };
}

export function hasFirebaseConfig(): boolean {
  return readFirebaseConfig() != null;
}
