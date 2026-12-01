import React, { useState } from 'react';
import {
  Plus,
  Pencil,
  AlertTriangle,
  RotateCcw,
  LayoutGrid,
} from 'lucide-react';
import StatusBadge from '../common/StatusBadge';
import Modal from '../common/Modal';
import { getRoomAvailableSeatCount } from '../../utils/allocationUtils';
import { roomService } from '../../services/roomService';

export default function RoomManagement({
  rooms,
  setRooms,
  onInspectRoomSeats,
  onTriggerRoomCancellation,
  addToast,
}) {
  const [formOpen, setFormOpen] = useState(false);
  const [editingRoom, setEditingRoom] = useState(null);
  const [formData, setFormData] = useState({
    name: '',
    building: '',
    rows: 8,
    cols: 6,
  });

  const totalCapacity = rooms.reduce((sum, r) => sum + r.rows * r.cols, 0);
  const activeCapacity = rooms.reduce((sum, r) => sum + getRoomAvailableSeatCount(r), 0);

  const openAddModal = () => {
    setEditingRoom(null);
    setFormData({
      name: `Room ${String.fromCharCode(65 + rooms.length)}`,
      building: 'New Exam Block',
      rows: 8,
      cols: 6,
    });
    setFormOpen(true);
  };

  const openEditModal = (room) => {
    setEditingRoom(room);
    setFormData({
      name: room.name,
      building: room.building || '',
      rows: room.rows,
      cols: room.cols,
    });
    setFormOpen(true);
  };

  const handleSaveRoom = async (e) => {
    e.preventDefault();
    const rows = Math.max(1, Number(formData.rows));
    const cols = Math.max(1, Number(formData.cols));

    if (editingRoom) {
      const payload = {
        name: formData.name.trim(),
        building: formData.building.trim(),
        rows,
        cols,
      };
      const res = await roomService.updateRoom(editingRoom.id, payload);
      if (!res.ok && !res.isNetworkError && res.error) {
        addToast(res.error, 'error');
        return;
      }
      const updated = res.ok && res.data ? res.data : {
        ...editingRoom,
        ...payload,
        totalSeats: rows * cols,
      };
      setRooms((prev) =>
        prev.map((r) => (r.id === editingRoom.id ? updated : r))
      );
      addToast(`Updated ${formData.name}.`, 'success');
    } else {
      const newRoom = {
        id: `room-${Date.now()}`,
        name: formData.name.trim(),
        building: formData.building.trim(),
        rows,
        cols,
        totalSeats: rows * cols,
        status: 'Available',
        brokenSeats: [],
        blockedSeats: [],
      };
      const res = await roomService.createRoom(newRoom);
      if (!res.ok && !res.isNetworkError && res.error) {
        addToast(res.error, 'error');
        return;
      }
      setRooms((prev) => [...prev, res.ok && res.data ? res.data : newRoom]);
      addToast(`Added room ${newRoom.name} (${rows * cols} seats).`, 'success');
    }
    setFormOpen(false);
  };

  const handleRestoreRoom = async (room) => {
    const res = await roomService.updateRoom(room.id, { status: 'AVAILABLE' });
    if (!res.ok && !res.isNetworkError && res.error) {
      addToast(res.error, 'error');
      return;
    }
    setRooms((prev) =>
      prev.map((r) => (r.id === room.id ? (res.ok && res.data ? res.data : { ...r, status: 'Available' }) : r))
    );
    addToast(`${room.name} restored and marked Available.`, 'success');
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Room Management</h1>
          <p className="page-subtitle">
            {rooms.length} halls • Total Physical Capacity: <strong>{totalCapacity}</strong> seats •
            Currently Available: <strong>{activeCapacity}</strong> seats
          </p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openAddModal}>
          <Plus size={16} />
          Add Room
        </button>
      </div>

      <div className="card">
        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Room Name</th>
                <th>Dimensions</th>
                <th>Total Seats</th>
                <th>Available Seats</th>
                <th>Broken / Blocked</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {rooms.map((room) => {
                const total = room.rows * room.cols;
                const available = getRoomAvailableSeatCount(room);
                const brokenCount = (room.brokenSeats || []).length;
                const blockedCount = (room.blockedSeats || []).length;

                return (
                  <tr key={room.id}>
                    <td>
                      <div style={{ fontWeight: 600 }}>{room.name}</div>
                      <div style={{ fontSize: 12, color: 'var(--color-text-muted)' }}>
                        {room.building}
                      </div>
                    </td>
                    <td>
                      {room.rows} × {room.cols}
                    </td>
                    <td style={{ fontWeight: 600 }}>{total}</td>
                    <td>{available}</td>
                    <td>
                      {brokenCount} broken / {blockedCount} blocked
                    </td>
                    <td>
                      <StatusBadge status={room.status} />
                    </td>
                    <td>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          onClick={() => onInspectRoomSeats(room.id)}
                        >
                          <LayoutGrid size={13} />
                          Layout
                        </button>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          onClick={() => openEditModal(room)}
                        >
                          <Pencil size={13} />
                          Edit
                        </button>
                        {room.status === 'Available' ? (
                          <button
                            type="button"
                            className="btn btn-danger-outline btn-sm"
                            onClick={() => onTriggerRoomCancellation(room)}
                          >
                            <AlertTriangle size={13} />
                            Mark Room Unavailable
                          </button>
                        ) : (
                          <button
                            type="button"
                            className="btn btn-success btn-sm"
                            onClick={() => handleRestoreRoom(room)}
                          >
                            <RotateCcw size={13} />
                            Restore Room
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      <Modal
        isOpen={formOpen}
        onClose={() => setFormOpen(false)}
        title={editingRoom ? `Edit ${editingRoom.name}` : 'Add Examination Room'}
        footer={
          <>
            <button type="button" className="btn btn-outline" onClick={() => setFormOpen(false)}>
              Cancel
            </button>
            <button type="submit" form="room-form" className="btn btn-primary">
              {editingRoom ? 'Save Room' : 'Add Room'}
            </button>
          </>
        }
      >
        <form id="room-form" onSubmit={handleSaveRoom} className="form-grid">
          <div className="form-group">
            <label className="form-label">Room Name</label>
            <input
              type="text"
              className="form-input"
              value={formData.name}
              onChange={(e) => setFormData({ ...formData, name: e.target.value })}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label">Building / Floor</label>
            <input
              type="text"
              className="form-input"
              value={formData.building}
              onChange={(e) => setFormData({ ...formData, building: e.target.value })}
            />
          </div>
          <div className="form-group">
            <label className="form-label">Rows</label>
            <input
              type="number"
              min="1"
              max="30"
              className="form-input"
              value={formData.rows}
              onChange={(e) => setFormData({ ...formData, rows: Number(e.target.value) })}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label">Columns</label>
            <input
              type="number"
              min="1"
              max="20"
              className="form-input"
              value={formData.cols}
              onChange={(e) => setFormData({ ...formData, cols: Number(e.target.value) })}
              required
            />
          </div>
        </form>
      </Modal>
    </div>
  );
}
