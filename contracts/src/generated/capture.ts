/* eslint-disable */
/** Generated from JSON Schema. Do not edit. */

export interface Capture {
  id: string;
  text: string;
  title?: string | null;
  url?: string | null;
  sourceType:
    "PROCESS_TEXT" | "SHARE" | "URL" | "SCREENSHOT" | "CLIPBOARD" | "SCAN" | "PASTE" | "EXTENSION" | "IOS_SHARE";
  state: "NEW" | "QUIZZED" | "DISMISSED";
  createdAt: number;
  updatedAt: number;
  syncState: "LOCAL_ONLY" | "PENDING" | "SYNCED" | "CONFLICT";
}
