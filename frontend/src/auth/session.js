const STORAGE_KEY = 'session';

// Used only when the browser blocks localStorage (e.g. storage disabled): the session then lasts
// for this tab instead of breaking the app.
let fallback = null;

function read() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY));
  } catch {
    return fallback;
  }
}

/** The saved login ({ accessToken, expiresAt, user }), or null if there is none or it has expired. */
export function loadSession() {
  const session = read();
  if (session && new Date(session.expiresAt) > new Date()) {
    return session;
  }
  clearSession();
  return null;
}

export function saveSession(session) {
  fallback = session;
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
  } catch {
    // Kept in memory only
  }
}

export function clearSession() {
  fallback = null;
  try {
    localStorage.removeItem(STORAGE_KEY);
  } catch {
    // Nothing stored
  }
}
