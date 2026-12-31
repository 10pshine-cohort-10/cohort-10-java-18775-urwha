import axios from 'axios';
import { loadSession } from '../auth/session';

const client = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? 'http://localhost:8080',
});

let onSessionExpired = () => {};

/** Called by AuthProvider so a rejected or expired token logs the user out. */
export function setSessionExpiredHandler(handler) {
  onSessionExpired = handler;
}

client.interceptors.request.use((config) => {
  const session = loadSession();
  if (session) {
    config.headers.Authorization = `Bearer ${session.accessToken}`;
  }
  return config;
});

// A 401 from login means wrong credentials, which the login page shows. Anywhere else it means
// the token expired or is no longer valid, so the user is logged out.
client.interceptors.response.use(undefined, (error) => {
  if (error.response?.status === 401 && !error.config?.url?.startsWith('/api/auth/')) {
    onSessionExpired();
  }
  return Promise.reject(error);
});

export default client;
