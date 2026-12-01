import api from './api';

export const roomService = {
  async getRooms() {
    try {
      const { data } = await api.get('/rooms');
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async createRoom(room) {
    try {
      const { data } = await api.post('/rooms', room);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async updateRoom(id, room) {
    try {
      const { data } = await api.put(`/rooms/${encodeURIComponent(id)}`, room);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async deleteRoom(id) {
    try {
      const { data } = await api.delete(`/rooms/${encodeURIComponent(id)}`);
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },

  async updateSeatStatus(roomId, seatNumber, status) {
    try {
      const { data } = await api.put(
        `/rooms/${encodeURIComponent(roomId)}/seats/${encodeURIComponent(seatNumber)}`,
        { status }
      );
      return { ok: true, fromBackend: true, data };
    } catch (err) {
      return { ok: false, isNetworkError: Boolean(err.isNetworkError), error: err.friendlyMessage };
    }
  },
};
