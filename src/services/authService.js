import api from './api';

export const authService = {
  async login({ identifier, password, role }) {
    try {
      const { data } = await api.post('/auth/login', {
        identifier,
        password,
        role,
      });
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return {
        ok: false,
        isNetworkError: Boolean(err.isNetworkError),
        error: err.friendlyMessage || 'Authentication failed.',
      };
    }
  },

  async register(payload) {
    try {
      const { data } = await api.post('/auth/register', payload);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return {
        ok: false,
        isNetworkError: Boolean(err.isNetworkError),
        error: err.friendlyMessage || 'Registration failed.',
      };
    }
  },
};
