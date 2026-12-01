import React, { useState } from 'react';
import { CheckCircle2, Ban, Wrench, Armchair } from 'lucide-react';
import StatusBadge from '../common/StatusBadge';
import { buildRoomSeatMap } from '../../utils/allocationUtils';
import { roomService } from '../../services/roomService';

export default function SeatManagement({
  rooms,
  setRooms,
  allocationsBySlot,
  selectedRoomId,
  onSelectRoomId,
  addToast,
}) {
  const activeRoom = rooms.find((r) => r.id === selectedRoomId) || rooms[0];
  const [selectedSeat, setSelectedSeat] = useState(null);

  // Use first published/generated slot to show allocated seats overlay
  const sampleSlot =
    Object.values(allocationsBySlot).find((s) => s.assignments.length > 0) || null;
  const roomAssignments = (sampleSlot?.assignments || []).filter(
    (a) => a.roomName === activeRoom?.name
  );
  const assignmentMap = new Map(roomAssignments.map((a) => [a.seatId, a]));

  const seats = activeRoom ? buildRoomSeatMap(activeRoom) : [];

  const updateSeatStatus = async (seatId, nextStatus) => {
    if (!activeRoom) return;
    const res = await roomService.updateSeatStatus(activeRoom.id, seatId, nextStatus.toUpperCase());
    if (!res.ok && !res.isNetworkError && res.error) {
      addToast(res.error, 'error');
      return;
    }
    setRooms((prev) =>
      prev.map((room) => {
        if (room.id !== activeRoom.id) return room;
        const broken = new Set(room.brokenSeats || []);
        const blocked = new Set(room.blockedSeats || []);
        broken.delete(seatId);
        blocked.delete(seatId);
        if (nextStatus === 'Broken') broken.add(seatId);
        if (nextStatus === 'Blocked') blocked.add(seatId);
        return {
          ...room,
          brokenSeats: [...broken],
          blockedSeats: [...blocked],
        };
      })
    );
    setSelectedSeat((prev) => (prev ? { ...prev, status: nextStatus } : null));
    addToast(`Seat ${seatId} in ${activeRoom.name} marked as ${nextStatus}.`, 'info');
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Visual Seat Management</h1>
          <p className="page-subtitle">
            Click any seat in the room grid to mark it Available, Broken, or Blocked. Broken and
            blocked seats are excluded from all future allocations.
          </p>
        </div>

        <select
          className="form-select"
          style={{ width: 220 }}
          value={activeRoom?.id || ''}
          onChange={(e) => {
            onSelectRoomId(e.target.value);
            setSelectedSeat(null);
          }}
          aria-label="Select room for seat management"
        >
          {rooms.map((r) => (
            <option key={r.id} value={r.id}>
              {r.name} ({r.rows}×{r.cols} = {r.rows * r.cols})
            </option>
          ))}
        </select>
      </div>

      {activeRoom && (
        <div className="grid-allocation">
          <div className="card">
            <div className="card-header">
              <div>
                <h3 className="card-title">Seat Inspector</h3>
                <p className="card-subtitle">Select a seat on the grid to update its status</p>
              </div>
            </div>
            <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              <div>
                <div className="slip-field-label">Room Summary</div>
                <div style={{ fontWeight: 600, fontSize: 15 }}>{activeRoom.name}</div>
                <div style={{ fontSize: 12.5, color: 'var(--color-text-secondary)' }}>
                  {activeRoom.building} • Status: <StatusBadge status={activeRoom.status} />
                </div>
              </div>

              <div className="grid-2" style={{ gap: 10 }}>
                <div className="card" style={{ padding: 12, boxShadow: 'none' }}>
                  <div className="slip-field-label">Broken Seats</div>
                  <div style={{ fontSize: 18, fontWeight: 700, color: 'var(--color-error)' }}>
                    {(activeRoom.brokenSeats || []).length}
                  </div>
                </div>
                <div className="card" style={{ padding: 12, boxShadow: 'none' }}>
                  <div className="slip-field-label">Blocked Seats</div>
                  <div style={{ fontSize: 18, fontWeight: 700, color: 'var(--color-text-secondary)' }}>
                    {(activeRoom.blockedSeats || []).length}
                  </div>
                </div>
              </div>

              {selectedSeat ? (
                <div
                  style={{
                    padding: 14,
                    borderRadius: 'var(--radius-sm)',
                    backgroundColor: 'var(--color-surface-muted)',
                    border: '1px solid var(--color-border)',
                    display: 'flex',
                    flexDirection: 'column',
                    gap: 10,
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <strong style={{ fontSize: 16 }}>{selectedSeat.seatId}</strong>
                    <StatusBadge
                      status={
                        selectedSeat.assigned && selectedSeat.status === 'Available'
                          ? 'Allocated'
                          : selectedSeat.status
                      }
                    />
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--color-text-secondary)' }}>
                    Row {selectedSeat.row} • Column {selectedSeat.col}
                  </div>
                  {selectedSeat.assigned && (
                    <div style={{ fontSize: 13 }}>
                      Assigned to <strong>{selectedSeat.assigned.rollNumber}</strong> (
                      {selectedSeat.assigned.branch})
                    </div>
                  )}

                  <div style={{ display: 'flex', flexDirection: 'column', gap: 8, marginTop: 4 }}>
                    <button
                      type="button"
                      className="btn btn-success btn-sm"
                      onClick={() => updateSeatStatus(selectedSeat.seatId, 'Available')}
                    >
                      <CheckCircle2 size={14} />
                      Mark Available
                    </button>
                    <button
                      type="button"
                      className="btn btn-danger btn-sm"
                      onClick={() => updateSeatStatus(selectedSeat.seatId, 'Broken')}
                    >
                      <Wrench size={14} />
                      Mark Broken
                    </button>
                    <button
                      type="button"
                      className="btn btn-outline btn-sm"
                      onClick={() => updateSeatStatus(selectedSeat.seatId, 'Blocked')}
                    >
                      <Ban size={14} />
                      Mark Blocked
                    </button>
                  </div>
                </div>
              ) : (
                <div className="alert alert-info">
                  <Armchair size={17} />
                  <span>Click any seat tile on the right to inspect or change its condition.</span>
                </div>
              )}
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <div>
                <h3 className="card-title">{activeRoom.name} — Physical Seat Grid</h3>
                <p className="card-subtitle">
                  {activeRoom.rows} rows × {activeRoom.cols} columns ({activeRoom.rows * activeRoom.cols} seats)
                </p>
              </div>
              <div className="legend-row">
                <span className="legend-item">
                  <span className="legend-swatch" style={{ backgroundColor: '#ffffff', borderStyle: 'dashed', borderColor: '#94a3b8' }} />
                  Available
                </span>
                <span className="legend-item">
                  <span className="legend-swatch" style={{ backgroundColor: 'var(--branch-cse-bg)', borderColor: 'var(--branch-cse)' }} />
                  Allocated
                </span>
                <span className="legend-item">
                  <span className="legend-swatch" style={{ backgroundColor: 'var(--seat-unavailable-bg)', borderColor: '#64748b' }} />
                  Broken / Blocked
                </span>
              </div>
            </div>
            <div className="card-body">
              <div className="room-board-shell">
                <div className="invigilator-desk">Invigilator Desk</div>
                <div
                  className="seat-grid-matrix"
                  style={{
                    gridTemplateColumns: `repeat(${activeRoom.cols}, minmax(74px, 1fr))`,
                  }}
                >
                  {seats.map((seat) => {
                    const assigned = assignmentMap.get(seat.seatId);
                    const isBrokenOrBlocked =
                      seat.status === 'Broken' || seat.status === 'Blocked';
                    const isSelected = selectedSeat?.seatId === seat.seatId;

                    let cls = 'seat-empty';
                    if (isBrokenOrBlocked) cls = 'seat-unavailable';
                    else if (assigned) cls = `seat-${assigned.branch.toLowerCase()}`;

                    return (
                      <button
                        key={seat.seatId}
                        type="button"
                        className={`seat-cell ${cls} ${isSelected ? 'seat-highlight' : ''}`}
                        onClick={() => setSelectedSeat({ ...seat, assigned })}
                      >
                        <span className="seat-id-label">{seat.seatId}</span>
                        {isBrokenOrBlocked ? (
                          <span style={{ fontSize: 10, fontWeight: 600 }}>{seat.status}</span>
                        ) : assigned ? (
                          <span className="seat-roll-label">{assigned.rollNumber}</span>
                        ) : (
                          <span style={{ fontSize: 10 }}>Available</span>
                        )}
                      </button>
                    );
                  })}
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
