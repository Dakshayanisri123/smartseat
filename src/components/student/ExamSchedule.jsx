import React, { useState, useMemo } from 'react';
import { Search, Eye, Filter } from 'lucide-react';
import StatusBadge from '../common/StatusBadge';

export default function ExamSchedule({
  studentExams,
  studentAllocations,
  globalSearch,
  onViewSeat,
}) {
  const [search, setSearch] = useState('');
  const [dateFilter, setDateFilter] = useState('All');
  const [subjectFilter, setSubjectFilter] = useState('All');

  const dates = useMemo(
    () => ['All', ...new Set(studentExams.map((e) => e.date))],
    [studentExams]
  );
  const subjects = useMemo(
    () => ['All', ...new Set(studentExams.map((e) => e.subject))],
    [studentExams]
  );

  const combinedSearch = (search || globalSearch || '').toLowerCase().trim();

  const rows = useMemo(() => {
    return studentExams
      .map((exam) => {
        const alloc = studentAllocations.find(
          (a) => a.examId === exam.id || a.subject === exam.subject
        );
        return {
          exam,
          alloc,
          status: alloc ? 'Published' : 'Pending',
        };
      })
      .filter(({ exam, alloc }) => {
        if (dateFilter !== 'All' && exam.date !== dateFilter) return false;
        if (subjectFilter !== 'All' && exam.subject !== subjectFilter) return false;
        if (combinedSearch) {
          const haystack = `${exam.subject} ${exam.date} ${alloc?.roomName || ''} ${
            alloc?.seatId || ''
          }`.toLowerCase();
          if (!haystack.includes(combinedSearch)) return false;
        }
        return true;
      });
  }, [studentExams, studentAllocations, dateFilter, subjectFilter, combinedSearch]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Exam Schedule</h1>
          <p className="page-subtitle">
            View your registered examinations, assigned rooms, and published seat numbers.
          </p>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <div className="toolbar" style={{ width: '100%' }}>
            <div className="search-input-wrap" style={{ flex: 1, maxWidth: 320 }}>
              <Search size={15} />
              <input
                type="text"
                className="form-input"
                placeholder="Search subject, room, or seat..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>

            <div className="toolbar-group">
              <Filter size={15} color="#64748b" />
              <select
                className="form-select"
                style={{ width: 150 }}
                value={dateFilter}
                onChange={(e) => setDateFilter(e.target.value)}
                aria-label="Filter by date"
              >
                {dates.map((d) => (
                  <option key={d} value={d}>
                    {d === 'All' ? 'All Dates' : d}
                  </option>
                ))}
              </select>

              <select
                className="form-select"
                style={{ width: 190 }}
                value={subjectFilter}
                onChange={(e) => setSubjectFilter(e.target.value)}
                aria-label="Filter by subject"
              >
                {subjects.map((s) => (
                  <option key={s} value={s}>
                    {s === 'All' ? 'All Subjects' : s}
                  </option>
                ))}
              </select>
            </div>
          </div>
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
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {rows.length === 0 ? (
                <tr>
                  <td colSpan={7} style={{ textAlign: 'center', padding: 28, color: 'var(--color-text-muted)' }}>
                    No exams match the current search or filters.
                  </td>
                </tr>
              ) : (
                rows.map(({ exam, alloc, status }) => (
                  <tr key={exam.id}>
                    <td style={{ fontWeight: 600 }}>{exam.subject}</td>
                    <td>{exam.date}</td>
                    <td>{exam.shortTime || exam.timeSlot}</td>
                    <td>{alloc ? alloc.roomName : 'Pending'}</td>
                    <td style={{ fontWeight: 700, color: 'var(--color-secondary)' }}>
                      {alloc ? alloc.seatId : 'Not Assigned'}
                    </td>
                    <td>
                      <StatusBadge status={status} />
                    </td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        disabled={!alloc}
                        onClick={() => alloc && onViewSeat(alloc)}
                      >
                        <Eye size={14} />
                        View Seat
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
