import React from 'react';
import { AlertTriangle, CheckCircle2, ArrowRight } from 'lucide-react';
import Modal from '../common/Modal';
import StatusBadge from '../common/StatusBadge';

export default function RoomCancellationModal({
  preview,
  onClose,
  onConfirm,
}) {
  if (!preview) return null;

  return (
    <Modal
      isOpen={Boolean(preview)}
      onClose={onClose}
      size="lg"
      title={`Room Cancellation & Reallocation — ${preview.room.name}`}
      footer={
        <>
          <button type="button" className="btn btn-outline" onClick={onClose}>
            Cancel
          </button>
          <button
            type="button"
            className="btn btn-warning"
            onClick={onConfirm}
          >
            Confirm Reallocation (Draft)
          </button>
        </>
      }
    >
      <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        <div className="alert alert-warning">
          <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: 2 }} />
          <div>
            Marking <strong>{preview.room.name}</strong> unavailable affects{' '}
            <strong>{preview.displacedCount}</strong> seat assignment(s) across{' '}
            <strong>{preview.slotPreviews.length}</strong> time slot(s). Changes will remain in
            draft/validated state until you explicitly publish.
          </div>
        </div>

        {preview.slotPreviews.map((sp) => (
          <div key={sp.slotKey} className="card" style={{ boxShadow: 'none' }}>
            <div className="card-header" style={{ padding: '12px 16px' }}>
              <div>
                <div style={{ fontWeight: 600 }}>
                  {sp.date} • {sp.timeSlot}
                </div>
                <div style={{ fontSize: 12, color: 'var(--color-text-secondary)' }}>
                  Total Students: {sp.totalStudents} • Remaining Capacity: {sp.remainingCapacity} seats
                </div>
              </div>
              <StatusBadge status={sp.sufficientCapacity ? 'Sufficient' : 'Insufficient'} />
            </div>

            <div className="card-body" style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
              {!sp.sufficientCapacity && (
                <div className="alert alert-error">
                  <AlertTriangle size={16} />
                  <span>
                    Insufficient capacity! {sp.unallocatedCount} student(s) cannot be seated in
                    remaining open rooms.
                  </span>
                </div>
              )}

              {sp.validation && (
                <div
                  className={`alert ${
                    sp.validation.isValid ? 'alert-success' : 'alert-warning'
                  }`}
                >
                  <CheckCircle2 size={16} />
                  <span>
                    Validation: {sp.validation.adjacencyPairsChecked} pairs checked •{' '}
                    {sp.validation.constraintViolations} adjacency violations •{' '}
                    {sp.validation.brokenSeatsUsed} broken seats used
                  </span>
                </div>
              )}

              {sp.changedSeats.length > 0 && (
                <div>
                  <div style={{ fontSize: 12.5, fontWeight: 600, marginBottom: 6 }}>
                    Preview of Reassigned Student Seats ({sp.changedSeats.length} moved, showing first 12):
                  </div>
                  <div className="table-wrapper">
                    <table className="data-table" style={{ fontSize: 12.5 }}>
                      <thead>
                        <tr>
                          <th>Roll Number</th>
                          <th>Student</th>
                          <th>Branch</th>
                          <th>Previous Seat</th>
                          <th></th>
                          <th>New Seat</th>
                        </tr>
                      </thead>
                      <tbody>
                        {sp.changedSeats.slice(0, 12).map((ch) => (
                          <tr key={`${sp.slotKey}-${ch.rollNumber}`}>
                            <td style={{ fontWeight: 600 }}>{ch.rollNumber}</td>
                            <td>{ch.studentName}</td>
                            <td>
                              <StatusBadge status={ch.branch} />
                            </td>
                            <td>
                              {ch.oldRoom} ({ch.oldSeat})
                            </td>
                            <td>
                              <ArrowRight size={14} />
                            </td>
                            <td style={{ fontWeight: 600, color: 'var(--color-secondary)' }}>
                              {ch.newRoom ? `${ch.newRoom} (${ch.newSeat})` : 'Unallocated'}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}
            </div>
          </div>
        ))}
      </div>
    </Modal>
  );
}
