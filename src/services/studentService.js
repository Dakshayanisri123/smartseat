import api from './api';

export const studentService = {
  async getStudents(params) {
    try {
      const { data } = await api.get('/students', { params });
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async createStudent(student) {
    try {
      const { data } = await api.post('/students', student);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async updateStudent(id, student) {
    try {
      const { data } = await api.put(`/students/${encodeURIComponent(id)}`, student);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async deleteStudent(id) {
    try {
      const { data } = await api.delete(`/students/${encodeURIComponent(id)}`);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async importStudents(students) {
    try {
      const { data } = await api.post('/students/import', students);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async getStudentSeat(rollNumber) {
    try {
      const { data } = await api.get(`/students/${encodeURIComponent(rollNumber)}/seat`);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },
};
