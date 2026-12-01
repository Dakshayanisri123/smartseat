import axios from 'axios';

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('smartseat_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const isNetworkError =
      !error.response || error.code === 'ECONNABORTED' || error.code === 'ERR_NETWORK';
    const message = isNetworkError
      ? 'Backend API unavailable — operating in local Demo Mode.'
      : error.response?.data?.detail || error.response?.data?.message || error.message;

    return Promise.reject({
      ...error,
      isNetworkError,
      friendlyMessage: message,
    });
  }
);

export default api;
