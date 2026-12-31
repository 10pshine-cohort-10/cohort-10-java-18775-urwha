import { useCallback, useEffect, useMemo, useState } from 'react';
import * as authApi from '../api/auth';
import { setSessionExpiredHandler } from '../api/client';
import { AuthContext } from './AuthContext';
import { clearSession, loadSession, saveSession } from './session';

/** setTimeout fires immediately for anything longer (about 24.8 days). */
const MAX_TIMEOUT_MS = 2 ** 31 - 1;

export default function AuthProvider({ children }) {
  const [session, setSession] = useState(loadSession);

  const start = useCallback((authResponse) => {
    saveSession(authResponse);
    setSession(authResponse);
  }, []);

  const logout = useCallback(() => {
    clearSession();
    setSession(null);
  }, []);

  useEffect(() => setSessionExpiredHandler(logout), [logout]);

  // Log out when the token expires. The focus check catches timers that were paused while the
  // computer slept; delays too long for setTimeout are left to that check and the API's 401.
  useEffect(() => {
    if (!session) {
      return undefined;
    }
    const expiresAt = new Date(session.expiresAt);
    const logoutIfExpired = () => {
      if (expiresAt <= new Date()) {
        logout();
      }
    };
    const delay = expiresAt - Date.now();
    const timer = delay <= MAX_TIMEOUT_MS ? setTimeout(logout, delay) : undefined;
    window.addEventListener('focus', logoutIfExpired);
    return () => {
      clearTimeout(timer);
      window.removeEventListener('focus', logoutIfExpired);
    };
  }, [session, logout]);

  const value = useMemo(() => ({
    user: session?.user ?? null,
    login: async (emailOrPhone, password) => start(await authApi.login(emailOrPhone, password)),
    register: async (account) => start(await authApi.register(account)),
    logout,
  }), [session, start, logout]);

  return <AuthContext value={value}>{children}</AuthContext>;
}
