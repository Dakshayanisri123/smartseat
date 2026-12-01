import React from 'react';
import { Download, Printer, MapPin, AlertCircle } from 'lucide-react';
import StatusBadge from '../common/StatusBadge';
import SeatingGrid from './SeatingGrid';
import { downloadStudentSeatSlipPDF } from '../../utils/exportUtils';

export default function SeatDetails({
  student,
  selectedAssignment,
  studentAllocations,
  allPublishedAssignments,
  rooms,
  onSelectAssignment,
}) {
  if (!selectedAssignment) {
    return (
      <div className="card card-body">
        <div className="alert alert-warning">
          <AlertCircle size={18} />
          <span>
            No published seat assignment is currently available for your account. Once the
            Examination Cell publishes your seating chart, your hall ticket and room map will
            appear here.
          </span>
        </div>
      </div>
    );
  }

  const roomObj = rooms.find((r) => r.name === selectedAssignment.roomName);
  const roomSlotAssignments = allPublishedAssignments.filter(
    (a) =>
      a.roomName === selectedAssignment.roomName &&
      a.date === selectedAssignment.date &&
      a.time === selectedAssignment.time
  );

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Seat Details &amp; Hall Ticket</h1>
          <p className="page-subtitle">
            Verified seat assignment card and room position map.
          </p>
        </div>

        <div className="toolbar-group no-print">
          {studentAllocations.length > 1 && (
            <select
              className="form-select"
              style={{ width: 230 }}
              value={selectedAssignment.examId}
              onChange={(e) => {
                const found = studentAllocations.find((a) => a.examId === e.target.value);
                if (found) onSelectAssignment(found);
              }}
              aria-label="Select exam seat slip"
            >
              {studentAllocations.map((a) => (
                <option key={a.examId} value={a.examId}>
                  {a.subject} ({a.date})
                </option>
              ))}
            </select>
          )}
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => window.print()}
          >
            <Printer size={16} />
            Print Slip
          </button>
          <button
            type="button"
            className="btn btn-primary"
            onClick={() =>
              downloadStudentSeatSlipPDF({ student, assignment: selectedAssignment })
            }
          >
            <Download size={16} />
            Download Seat Slip (PDF)
          </button>
        </div>
      </div>

      <div className="seat-slip-card">
        <div className="seat-slip-header">
          <div>
            <div style={{ fontSize: 12, textTransform: 'uppercase', letterSpacing: '0.06em', color: '#bfdbfe' }}>
              Official Examination Seat Assignment
            </div>
            <div style={{ fontSize: 20, fontWeight: 700, marginTop: 2 }}>
              {selectedAssignment.subject}
            </div>
          </div>
          <div style={{ textAlign: 'right' }}>
            <StatusBadge status={selectedAssignment.status || 'Published'} />
            <div style={{ fontSize: 12, color: '#cbd5e1', marginTop: 4 }}>
              Exam ID: {selectedAssignment.examId}
            </div>
          </div>
        </div>

        <div className="seat-slip-grid">
          <div>
            <div className="slip-field-label">Subject</div>
            <div className="slip-field-value">{selectedAssignment.subject}</div>
          </div>
          <div>
            <div className="slip-field-label">Exam Date</div>
            <div className="slip-field-value">{selectedAssignment.date}</div>
          </div>
          <div>
            <div className="slip-field-label">Exam Time</div>
            <div className="slip-field-value">{selectedAssignment.time}</div>
          </div>
          <div>
            <div className="slip-field-label">Room Name</div>
            <div className="slip-field-value" style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <MapPin size={16} color="var(--color-secondary)" />
              {selectedAssignment.roomName}
            </div>
          </div>
          <div>
            <div className="slip-field-label">Seat Number</div>
            <div className="slip-field-value" style={{ color: 'var(--color-secondary)', fontSize: 19 }}>
              {selectedAssignment.seatId}
            </div>
          </div>
          <div>
            <div className="slip-field-label">Row / Column</div>
            <div className="slip-field-value">
              Row {selectedAssignment.row} • Column {selectedAssignment.col}
            </div>
          </div>
          <div>
            <div className="slip-field-label">Student Name</div>
            <div className="slip-field-value">{student.name}</div>
          </div>
          <div>
            <div className="slip-field-label">Roll Number</div>
            <div className="slip-field-value">{student.rollNumber}</div>
          </div>
          <div>
            <div className="slip-field-label">Branch &amp; Status</div>
            <div className="slip-field-value" style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
              <StatusBadge status={student.branch} />
              <StatusBadge status="Published" />
            </div>
          </div>
        </div>
      </div>

      <SeatingGrid
        room={roomObj}
        assignments={roomSlotAssignments}
        highlightRollNumber={student.rollNumber}
        title={`Visual Room Map — ${selectedAssignment.roomName} (Your Seat: ${selectedAssignment.seatId})`}
        subtitle={`Your assigned seat (${selectedAssignment.seatId}) is outlined in deep navy.`}
        readOnly
      />
    </div>
  );
}
