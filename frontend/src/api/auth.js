import client from './client';

/** Both return { accessToken, expiresAt, user }. */
export async function login(emailOrPhone, password) {
  const { data } = await client.post('/api/auth/login', { emailOrPhone, password });
  return data;
}

export async function register(account) {
  const { data } = await client.post('/api/auth/register', account);
  return data;
}
