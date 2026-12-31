import { request } from './client';

export const login = (phoneNumber, password) =>
  request('/api/auth/login', { method: 'POST', body: { phoneNumber, password }, auth: false });

export const register = (fullName, phoneNumber, password) =>
  request('/api/auth/register', { method: 'POST', body: { fullName, phoneNumber, password }, auth: false });