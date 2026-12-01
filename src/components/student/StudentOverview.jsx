import React from 'react';
import {
  Calendar,
  BookOpen,
  MapPin,
  Armchair,
  ArrowRight,
  Download,
  AlertCircle,
} from 'lucide-react';
import StatCard from '../common/StatCard';
import StatusBadge from '../common/StatusBadge';
import { downloadStudentSeatSlipPDF } from '../../utils/exportUtils';

export default function StudentOverview({
  student,
  studentExams,
  studentAllocations,
  onViewSeat,
  onNavigateTab,
}) {
  const nextAssignment = studentAllocations[0] || null;
  const nextExam = studentExams[0] || null;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <div className="student-profile-banner">
        <div>
          <div style={{ fontSize: 12, textTransform: 'uppercase', letterSpacing: '0.06em', color: '#93c5fd' }}>
            Student Examination Profile
          </div>
          <h1 style={{ fontSize: 24, fontWeight: 700, marginTop: 4 }}>{student.name}</h1>
          <div className="student-meta-pills">
            <span className="meta-pill">Roll No: <strong>{student.rollNumber}</strong></span>
            <span className="meta-pill">Branch: <strong>{student.branch}</strong></span>
            <span className="meta-pill">Year: <strong>Year {student.year}</strong></span>
          </div>
        </div>
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
          {nextAssignment && (
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => downloadStudentSeatSlipPDF({ student, assignment: nextAssignment })}
            >
              <Download size={16} />
              Download Seat Slip
            </button>
          )}
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => onNavigateTab('schedule')}
          >
            Full Exam Schedule
            <ArrowRight size={15} />
          </button>
        </div>
      </div>

      <div className="stats-grid">
        <StatCard
          label="Total Upcoming Exams"
          value={studentExams.length}
          hint={`${studentAllocations.length} seating published`}
          icon={BookOpen}
          tone="primary"
        />
        <StatCard
          label="Next Exam Date"
          value={nextAssignment?.date || nextExam?.date || 'TBD'}
          hint={nextAssignment ? nextAssignment.time : nextExam?.shortTime || 'Awaiting schedule'}
          icon={Calendar}
          tone="indigo"
        />
        <StatCard
          label="Next Exam Subject"
          value={nextAssignment?.subject || nextExam?.subject || 'None'}
          hint={nextAssignment ? 'Seat Published' : 'Pending Publication'}
          icon={BookOpen}
          tone="success"
        />
        <StatCard
          label="Assigned Room & Seat"
          value={nextAssignment ? `${nextAssignment.roomName} • ${nextAssignment.seatId}` : 'Not Published'}
          hint={
            nextAssignment
              ? `Row ${nextAssignment.row}, Column ${nextAssignment.col}`
              : 'Check back once Exam Cell publishes'
          }
          icon={Armchair}
          tone={nextAssignment ? 'success' : 'warning'}
        />
      </div>

      {!nextAssignment && (
        <div className="alert alert-warning">
          <AlertCircle size={18} style={{ flexShrink: 0, marginTop: 2 }} />
          <div>
            <strong>Seating Arrangement Not Published Yet:</strong> Your examination seat
            assignments will appear here as soon as the Exam Cell validates and publishes the chart.
          </div>
        </div>
      )}

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Published Seat Assignments</h2>
            <p className="card-subtitle">
              Click any exam to inspect the interactive hall map or download your hall ticket.
            </p>
          </div>
          <button
            type="button"
            className="btn btn-outline btn-sm"
            onClick={() => onNavigateTab('seating-chart')}
          >
            <MapPin size={15} />
            Open Room Chart
          </button>
        </div>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Subject</th>
                <th>Date</th>
                <th>Time</th>
                <th>Room</th>
                <th>Seat</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {studentExams.map((exam) => {
                const alloc = studentAllocations.find(
                  (a) => a.examId === exam.id || a.subject === exam.subject
                );
                return (
                  <tr key={exam.id}>
                    <td style={{ fontWeight: 600 }}>{exam.subject}</td>
                    <td>{exam.date}</td>
                    <td>{exam.shortTime || exam.timeSlot}</td>
                    <td>{alloc ? alloc.roomName : 'Pending'}</td>
                    <td style={{ fontWeight: 700, color: 'var(--color-secondary)' }}>
                      {alloc ? alloc.seatId : '—'}
                    </td>
                    <td>
                      <StatusBadge status={alloc ? 'Published' : 'Pending'} />
                    </td>
                    <td>
                      {alloc ? (
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          onClick={() => onViewSeat(alloc)}
                        >
                          View Seat
                        </button>
                      ) : (
                        <span style={{ color: 'var(--color-text-muted)', fontSize: 12.5 }}>
                          Awaiting release
                        </span>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
