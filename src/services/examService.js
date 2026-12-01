import api from './api';

export const examService = {
  async getExams(params) {
    try {
      const { data } = await api.get('/exams', { params });
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async createExam(exam) {
    try {
      const { data } = await api.post('/exams', exam);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async updateExam(id, exam) {
    try {
      const { data } = await api.put(`/exams/${encodeURIComponent(id)}`, exam);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async deleteExam(id) {
    try {
      const { data } = await api.delete(`/exams/${encodeURIComponent(id)}`);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },
};
