import React, { useState, useMemo } from 'react';
import {
  Search,
  Download,
  Printer,
  Send,
  FileSpreadsheet,
  CheckCircle2,
  AlertTriangle,
} from 'lucide-react';
import SeatingGrid from '../student/SeatingGrid';
import StatusBadge from '../common/StatusBadge';
import { validateSeatingArrangement } from '../../utils/validationUtils';
import { downloadRoomChartPDF, downloadSeatingCSV } from '../../utils/exportUtils';
import { allocationService } from '../../services/allocationService';

export default function SeatingCharts({
  exams,
  students,
  rooms,
  allocationsBySlot,
  setAllocationsBySlot,
  setExams,
  addNotification,
  addToast,
}) {
  const slotList = Object.values(allocationsBySlot);
  const [selectedSlotKey, setSelectedSlotKey] = useState(
    () => slotList[0]?.slotKey || ''
  );
  const [selectedRoomName, setSelectedRoomName] = useState('Hall A');
  const [rollSearch, setRollSearch] = useState('');

  const currentSlot = allocationsBySlot[selectedSlotKey] || slotList[0] || null;
  const slotAssignments = currentSlot?.assignments || [];

  const availableRoomsInSlot = useMemo(() => {
    const names = [...new Set(slotAssignments.map((a) => a.roomName))];
    return names.length > 0 ? names : rooms.map((r) => r.name);
  }, [slotAssignments, rooms]);

  const effectiveRoomName = availableRoomsInSlot.includes(selectedRoomName)
    ? selectedRoomName
    : availableRoomsInSlot[0];

  const roomObj = rooms.find((r) => r.name === effectiveRoomName);

  const roomAssignments = useMemo(
    () => slotAssignments.filter((a) => a.roomName === effectiveRoomName),
    [slotAssignments, effectiveRoomName]
  );

  const searchMatch = useMemo(() => {
    const q = rollSearch.trim().toLowerCase();
    if (!q) return null;
    return slotAssignments.find(
      (a) =>
        a.rollNumber.toLowerCase().includes(q) ||
        a.studentName.toLowerCase().includes(q)
    );
  }, [rollSearch, slotAssignments]);

  const handleJumpToSearchMatch = () => {
    if (searchMatch) {
      setSelectedRoomName(searchMatch.roomName);
    }
  };

  const handlePublish = async () => {
    if (!currentSlot) return;

    const slotExams = exams.filter(
      (e) => e.date === currentSlot.date && e.timeSlot === currentSlot.timeSlot
    );
    const expectedStudents = [];
    slotExams.forEach((ex) => {
      if (ex.assignedRollNumbers) {
        ex.assignedRollNumbers.forEach((roll) => {
          const st = students.find((s) => s.rollNumber === roll);
          if (st) expectedStudents.push(st);
        });
      } else {
        students.filter((s) => s.branch === ex.branch).forEach((s) => expectedStudents.push(s));
      }
    });

    const validation = validateSeatingArrangement({
      assignments: currentSlot.assignments,
      rooms,
      expectedStudents,
    });

    if (!validation.isValid) {
      addToast(
        `Cannot publish: ${validation.constraintViolations} adjacency violations, ${validation.unassignedStudents} unassigned students.`,
        'error'
      );
      return;
    }

    const pubRes = await allocationService.publishAllocation({ slotKey: currentSlot.slotKey });
    if (!pubRes.ok && !pubRes.isNetworkError && pubRes.error) {
      addToast(pubRes.error, 'error');
      return;
    }

    setAllocationsBySlot((prev) => ({
      ...prev,
      [currentSlot.slotKey]: {
        ...prev[currentSlot.slotKey],
        status: 'Published',
      },
    }));

    setExams((prev) =>
      prev.map((ex) =>
        ex.date === currentSlot.date && ex.timeSlot === currentSlot.timeSlot
          ? { ...ex, status: 'Published' }
          : ex
      )
    );

    addNotification(
      'Seating Chart Published',
      `${currentSlot.date} (${currentSlot.timeSlot}) is now published to students.`
    );
    addToast('Seating chart validated and published!', 'success');
  };

  const examSubjectSummary = useMemo(() => {
    const subjects = [...new Set(roomAssignments.map((a) => a.subject))];
    return subjects.join(' & ') || 'No exams allocated';
  }, [roomAssignments]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Seating Charts &amp; Publishing</h1>
          <p className="page-subtitle">
            Inspect room-wise seating grids, export PDF/CSV sheets, and publish verified charts.
          </p>
        </div>

        <div className="toolbar-group no-print">
          <button
            type="button"
            className="btn btn-outline"
            disabled={!roomObj || roomAssignments.length === 0}
            onClick={() =>
              downloadRoomChartPDF({
                room: roomObj,
                examLabel: examSubjectSummary,
                date: currentSlot?.date || '',
                time: currentSlot?.timeSlot || '',
                assignments: roomAssignments,
              })
            }
          >
            <Download size={15} />
            Download PDF
          </button>
          <button
            type="button"
            className="btn btn-outline"
            disabled={roomAssignments.length === 0}
            onClick={() =>
              downloadSeatingCSV({
                filename: `SmartSeat_${effectiveRoomName.replace(/\s+/g, '_')}.csv`,
                assignments: roomAssignments,
              })
            }
          >
            <FileSpreadsheet size={15} />
            Download CSV
          </button>
          <button type="button" className="btn btn-outline" onClick={() => window.print()}>
            <Printer size={15} />
            Print
          </button>
          {currentSlot && (
            <button
              type="button"
              className="btn btn-success"
              onClick={handlePublish}
              disabled={currentSlot.status === 'Published'}
            >
              <Send size={15} />
              {currentSlot.status === 'Published' ? 'Published' : 'Publish Seating Chart'}
            </button>
          )}
        </div>
      </div>

      <div className="card no-print">
        <div className="card-body">
          <div className="toolbar">
            <div className="toolbar-group">
              <select
                className="form-select"
                style={{ width: 250 }}
                value={currentSlot?.slotKey || ''}
                onChange={(e) => setSelectedSlotKey(e.target.value)}
                aria-label="Select exam slot"
              >
                {slotList.map((s) => (
                  <option key={s.slotKey} value={s.slotKey}>
                    {s.date} — {s.timeSlot} ({s.status})
                  </option>
                ))}
              </select>

              <select
                className="form-select"
                style={{ width: 170 }}
                value={effectiveRoomName}
                onChange={(e) => setSelectedRoomName(e.target.value)}
                aria-label="Select room"
              >
                {availableRoomsInSlot.map((name) => (
                  <option key={name} value={name}>
                    {name}
                  </option>
                ))}
              </select>

              {currentSlot && <StatusBadge status={currentSlot.status} />}
            </div>

            <div className="toolbar-group">
              <div className="search-input-wrap" style={{ minWidth: 240 }}>
                <Search size={15} />
                <input
                  type="text"
                  className="form-input"
                  placeholder="Search roll number or name..."
                  value={rollSearch}
                  onChange={(e) => setRollSearch(e.target.value)}
                />
              </div>
              {searchMatch && searchMatch.roomName !== effectiveRoomName && (
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={handleJumpToSearchMatch}
                >
                  Jump to {searchMatch.roomName}
                </button>
              )}
            </div>
          </div>

          {rollSearch.trim() && (
            <div style={{ marginTop: 12 }}>
              {searchMatch ? (
                <div className="alert alert-success">
                  <CheckCircle2 size={17} />
                  <span>
                    Found <strong>{searchMatch.rollNumber}</strong> ({searchMatch.studentName},{' '}
                    {searchMatch.branch}) in <strong>{searchMatch.roomName}</strong> at Seat{' '}
                    <strong>{searchMatch.seatId}</strong> (Row {searchMatch.row}, Col{' '}
                    {searchMatch.col}).
                  </span>
                </div>
              ) : (
                <div className="alert alert-warning">
                  <AlertTriangle size={17} />
                  <span>No student matching "{rollSearch}" found in this exam slot.</span>
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      <SeatingGrid
        room={roomObj}
        assignments={roomAssignments}
        highlightRollNumber={searchMatch?.rollNumber}
        title={`${effectiveRoomName} — ${examSubjectSummary}`}
        subtitle={`${currentSlot?.date || ''} • ${currentSlot?.timeSlot || ''} • ${
          roomAssignments.length
        } students seated`}
        readOnly
      />
    </div>
  );
}
