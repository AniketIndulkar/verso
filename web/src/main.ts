import { normalizeEmail } from "./email";
import { readConfig, submitWaitlist } from "./cloud";

const form = document.querySelector<HTMLFormElement>("#waitlist-form");
const status = document.querySelector<HTMLParagraphElement>("#waitlist-status");
const emailInput = document.querySelector<HTMLInputElement>("#email");
const platformInput = document.querySelector<HTMLSelectElement>("#platform");
const submit = form?.querySelector<HTMLButtonElement>("button[type='submit']");

function setStatus(message: string, kind: "ok" | "error" | "" = "") {
  if (!status) return;
  status.textContent = message;
  if (kind) status.dataset.kind = kind;
  else delete status.dataset.kind;
}

form?.addEventListener("submit", async (event) => {
  event.preventDefault();
  const email = normalizeEmail(emailInput?.value ?? "");
  const platform = platformInput?.value ?? "";
  if (!email) {
    setStatus("Enter a valid email address.", "error");
    emailInput?.focus();
    return;
  }
  const config = readConfig();
  if (!config) {
    setStatus("Waitlist signup needs this site's Firebase project.", "error");
    return;
  }
  if (submit) submit.disabled = true;
  setStatus("Saving…");
  try {
    const result = await submitWaitlist(config, email, platform);
    setStatus(
      result.stored ? "You're on the waitlist." : "That email is already on the waitlist.",
      "ok",
    );
    form.reset();
  } catch (error) {
    const message = error instanceof Error ? error.message : "Could not join the waitlist.";
    setStatus(message, "error");
  } finally {
    if (submit) submit.disabled = false;
  }
});
