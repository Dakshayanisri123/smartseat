import React, { useState } from 'react';
import { ZoomIn, ZoomOut, RotateCcw, Info } from 'lucide-react';
import { buildRoomSeatMap } from '../../utils/allocationUtils';
import StatusBadge from '../common/StatusBadge';

export default function SeatingGrid({
  room,
  assignments = [],
  highlightRollNumber,
  title,
  subtitle,
  readOnly = true,
  onSeatAction,
}) {
  const [zoom, setZoom] = useState(1);
  const [selectedSeatInfo, setSelectedSeatInfo] = useState(null);

  if (!room) {
    return (
      <div className="card card-body" style={{ textAlign: 'center', color: 'var(--color-text-muted)' }}>
        Select a room to inspect its seating grid.
      </div>
    );
  }

  const seats = buildRoomSeatMap(room);
  const assignmentBySeatId = new Map(assignments.map((a) => [a.seatId, a]));

  const handleSeatClick = (seat, assigned) => {
    const info = {
      seatId: seat.seatId,
      row: seat.row,
      col: seat.col,
      rollNumber: assigned ? assigned.rollNumber : 'Unassigned',
      studentName: assigned ? assigned.studentName : '—',
      branch: assigned ? assigned.branch : '—',
      status: assigned ? 'Allocated' : seat.status,
      subject: assigned ? assigned.subject : '—',
    };
    setSelectedSeatInfo(info);
    if (!readOnly && onSeatAction) {
      onSeatAction(seat, assigned);
    }
  };

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h3 className="card-title">{title || `${room.name} Seating Chart`}</h3>
          <p className="card-subtitle">
            {subtitle ||
              `${room.rows} Rows × ${room.cols} Columns (${room.rows * room.cols} seats) • ${room.building || ''}`}
          </p>
        </div>

        <div className="toolbar-group">
          <button
            type="button"
            className="btn btn-outline btn-sm"
            onClick={() => setZoom((z) => Math.max(0.65, +(z - 0.1).toFixed(2)))}
            aria-label="Zoom out"
          >
            <ZoomOut size={14} />
          </button>
          <span style={{ fontSize: 12.5, fontWeight: 600, minWidth: 44, textAlign: 'center' }}>
            {Math.round(zoom * 100)}%
          </span>
          <button
            type="button"
            className="btn btn-outline btn-sm"
            onClick={() => setZoom((z) => Math.min(1.3, +(z + 0.1).toFixed(2)))}
            aria-label="Zoom in"
          >
            <ZoomIn size={14} />
          </button>
          <button
            type="button"
            className="btn btn-ghost btn-sm"
            onClick={() => setZoom(1)}
            aria-label="Reset zoom"
          >
            <RotateCcw size={14} />
          </button>
        </div>
      </div>

      <div className="card-body">
        <div className="seating-toolbar">
          <div className="legend-row">
            <span className="legend-item">
              <span className="legend-swatch" style={{ backgroundColor: 'var(--branch-cse-bg)', borderColor: 'var(--branch-cse)' }} />
              CSE – Blue
            </span>
            <span className="legend-item">
              <span className="legend-swatch" style={{ backgroundColor: 'var(--branch-ece-bg)', borderColor: 'var(--branch-ece)' }} />
              ECE – Purple
            </span>
            <span className="legend-item">
              <span className="legend-swatch" style={{ backgroundColor: 'var(--branch-me-bg)', borderColor: 'var(--branch-me)' }} />
              ME – Orange
            </span>
            <span className="legend-item">
              <span className="legend-swatch" style={{ backgroundColor: 'var(--branch-civil-bg)', borderColor: 'var(--branch-civil)' }} />
              Civil – Green
            </span>
            <span className="legend-item">
              <span className="legend-swatch" style={{ backgroundColor: 'var(--seat-unavailable-bg)', borderColor: '#64748b' }} />
              Unavailable – Gray
            </span>
            <span className="legend-item">
              <span className="legend-swatch" style={{ backgroundColor: '#ffffff', borderStyle: 'dashed', borderColor: '#94a3b8' }} />
              Empty
            </span>
          </div>
        </div>

        <div className="room-board-shell">
          <div className="invigilator-desk">Invigilator Desk / Front Board</div>

          <div
            className="seat-grid-matrix"
            style={{
              gridTemplateColumns: `repeat(${room.cols}, minmax(78px, 1fr))`,
              transform: `scale(${zoom})`,
            }}
          >
            {seats.map((seat) => {
              const assigned = assignmentBySeatId.get(seat.seatId);
              const isHighlighted =
                highlightRollNumber && assigned?.rollNumber === highlightRollNumber;
              const isUnavailable =
                room.status === 'Unavailable' ||
                seat.status === 'Broken' ||
                seat.status === 'Blocked';

              let cls = 'seat-empty';
              if (isUnavailable) cls = 'seat-unavailable';
              else if (assigned) cls = `seat-${assigned.branch.toLowerCase()}`;

              return (
                <button
                  key={seat.seatId}
                  type="button"
                  className={`seat-cell ${cls} ${isHighlighted ? 'seat-highlight' : ''}`}
                  onClick={() => handleSeatClick(seat, assigned)}
                  title={
                    assigned
                      ? `${seat.seatId} • ${assigned.rollNumber} (${assigned.branch})`
                      : `${seat.seatId} • ${seat.status}`
                  }
                >
                  <span className="seat-id-label">{seat.seatId}</span>
                  {isUnavailable ? (
                    <span style={{ fontSize: 10, fontWeight: 600 }}>
                      {room.status === 'Unavailable' ? 'Closed' : seat.status}
                    </span>
                  ) : assigned ? (
                    <>
                      <span className="seat-roll-label">{assigned.rollNumber}</span>
                      <span style={{ fontSize: 9.5, opacity: 0.85 }}>{assigned.branch}</span>
                    </>
                  ) : (
                    <span style={{ fontSize: 10 }}>Empty</span>
                  )}
                </button>
              );
            })}
          </div>
        </div>

        {selectedSeatInfo && (
          <div
            className="alert alert-info"
            style={{
              marginTop: 14,
              alignItems: 'center',
              justifyContent: 'space-between',
              flexWrap: 'wrap',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
              <Info size={17} />
              <span>
                <strong>Seat ID:</strong> {selectedSeatInfo.seatId} (Row {selectedSeatInfo.row}, Col{' '}
                {selectedSeatInfo.col})
              </span>
              <span>•</span>
              <span>
                <strong>Roll Number:</strong> {selectedSeatInfo.rollNumber}
              </span>
              <span>•</span>
              <span>
                <strong>Branch:</strong> {selectedSeatInfo.branch}
              </span>
              <span>•</span>
              <span>
                <strong>Seat Status:</strong> <StatusBadge status={selectedSeatInfo.status} />
              </span>
            </div>
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={() => setSelectedSeatInfo(null)}
            >
              Dismiss
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
