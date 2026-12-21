const PREFS_DIAGNOSTICS = 'wachy_diagnostics_enabled';
const LOCAL_CRASH_LOGS = 'wachy_react_crash_logs';
const MAX_LOGS = 50;

export function isDiagnosticsEnabled(): boolean {
  try {
    const val = localStorage.getItem(PREFS_DIAGNOSTICS);
    return val === null ? true : val === 'true';
  } catch {
    return true;
  }
}

export function setDiagnosticsEnabled(enabled: boolean) {
  try {
    localStorage.setItem(PREFS_DIAGNOSTICS, String(enabled));
  } catch {}
}

export function logReactError(tag: string, message: string, error?: any) {
  if (!isDiagnosticsEnabled()) return;

  try {
    const sanitizedMsg = sanitizeText(message);
    const logEntry = `${new Date().toISOString()} [${tag}] ${sanitizedMsg} ${error?.message || ''}`;
    console.error(`[WachyReactCrash]`, logEntry, error);

    const raw = localStorage.getItem(LOCAL_CRASH_LOGS);
    let logs: string[] = raw ? JSON.parse(raw) : [];
    logs.push(logEntry);
    if (logs.length > MAX_LOGS) {
      logs = logs.slice(logs.length - MAX_LOGS);
    }
    localStorage.setItem(LOCAL_CRASH_LOGS, JSON.stringify(logs));
  } catch {}
}

function sanitizeText(input: string): string {
  let res = input;
  ['password', 'token', 'otp', 'auth', 'secret', 'credential'].forEach((p) => {
    if (res.toLowerCase().includes(p)) {
      res = `[SANITIZED_${p.toUpperCase()}]`;
    }
  });
  return res;
}
