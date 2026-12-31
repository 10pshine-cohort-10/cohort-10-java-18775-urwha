import { createContext, useContext } from 'react';

export const AuthContext = createContext(null);

/** { user, login, register, logout }; user is null when logged out. */
export function useAuth() {
  return useContext(AuthContext);
}
