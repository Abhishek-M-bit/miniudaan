import axios from 'axios';

const defaultBaseUrl = import.meta.env.DEV ? 'http://localhost:8080/api' : '/api';

function resolveApiBaseUrl(configuredUrl) {
  const trimmed = typeof configuredUrl === 'string' ? configuredUrl.trim() : '';
  if (!trimmed) {
    return defaultBaseUrl;
  }
  const normalized = trimmed.replace(/\/+$/, '');
  return normalized || '/';
}

export const API_BASE_URL = resolveApiBaseUrl(import.meta.env.VITE_API_BASE_URL);

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json'
  }
});

// Automatically attach the JWT token to protected requests.
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');

  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

// Clear stale expired tokens immediately when protected API calls return 401.
api.interceptors.response.use(
  (response) => response,
  (error) => {
    const requestUrl = String(error?.config?.url || '');
    const isAuthAttempt =
      requestUrl.includes('/users/login') || requestUrl.includes('/users/register');
    if (error?.response?.status === 401 && !isAuthAttempt) {
      localStorage.removeItem('token');
    }
    return Promise.reject(error);
  }
);

export default api;
