const BASE_URL = import.meta.env.VITE_API_URL;
const TOKEN_KEY = 'studybuddy_token';

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
};

let onUnauthorized = () => {};
export function setUnauthorizedHandler(fn) {
  onUnauthorized = fn;
}

export async function request(path, { method = 'GET', body, auth = true } = {}) {
  const headers = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const token = tokenStore.get();
  if (auth && token) headers.Authorization = `Bearer ${token}`;

  let res;
  try {
    res = await fetch(`${BASE_URL}${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new Error('Cannot reach the server. Please check your connection.');
  }

  let data = null;
  const text = await res.text();
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }

  if (!res.ok) {
    // an expired or invalid token: Spring Security answers 403 with no error body
    const sessionExpired = auth && (res.status === 401 || (res.status === 403 && !data?.error));
    if (sessionExpired) {
      onUnauthorized();
      throw new Error('Your session has expired. Please log in again.');
    }
    throw new Error(data?.error || data?.message || `Request failed (${res.status})`);
  }
  return data;
}