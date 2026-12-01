import api from './api';

export const allocationService = {
  async getAllocations() {
    try {
      const { data } = await api.get('/allocations');
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async generateAllocation(payload) {
    try {
      const { data } = await api.post('/allocations/generate', payload);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async validateAllocation(payload) {
    try {
      const { data } = await api.post('/allocations/validate', payload);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async reallocate(payload) {
    try {
      const { data } = await api.post('/allocations/reallocate', payload);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async publishAllocation(payload) {
    try {
      const { data } = await api.post('/allocations/publish', payload);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },
};
