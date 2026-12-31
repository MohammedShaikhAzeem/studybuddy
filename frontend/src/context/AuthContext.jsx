import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { setUnauthorizedHandler, tokenStore } from '../api/client';
import * as authApi from '../api/auth';

const AuthContext = createContext(null);
const USER_KEY = 'studybuddy_user';

function readSavedUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY));
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => (tokenStore.get() ? readSavedUser() : null));

  const logout = useCallback(() => {
    tokenStore.clear();
    localStorage.removeItem(USER_KEY);
    setUser(null);
  }, []);

  // if any request finds the token expired, log the student out everywhere
  useEffect(() => {
    setUnauthorizedHandler(logout);
  }, [logout]);

  function saveSession(res) {
    tokenStore.set(res.token);
    const info = { fullName: res.fullName, phoneNumber: res.phoneNumber };
    localStorage.setItem(USER_KEY, JSON.stringify(info));
    setUser(info);
  }

  const login = async (phone, password) => saveSession(await authApi.login(phone, password));
  const register = async (name, phone, password) =>
    saveSession(await authApi.register(name, phone, password));

  return (
    <AuthContext.Provider value={{ user, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}