import React, { useState, useMemo } from 'react';
import {
  Cpu,
  ShieldCheck,
  AlertTriangle,
  CheckCircle2,
  Send,
  Building2,
} from 'lucide-react';
import StatusBadge from '../common/StatusBadge';
import LoadingSpinner from '../common/LoadingSpinner';
import {
  generateCheckerboardAllocation,
  getRoomAvailableSeatCount,
} from '../../utils/allocationUtils';
import {
  validateSeatingArrangement,
  detectTimeSlotConflicts,
} from '../../utils/validationUtils';
import { allocationService } from '../../services/allocationService';

export default function AllocationPage({
  exams,
  setExams,
  students,
  rooms,
  allocationsBySlot,
  setAllocationsBySlot,
  onTriggerRoomCancellation,
  onNavigateCharts,
  addNotification,
  addToast,
}) {
  const slotGroups = useMemo(() => {
    const map = new Map();
    exams.forEach((ex) => {
      const key = `${ex.date}__${ex.timeSlot}`;
      if (!map.has(key)) {
        map.set(key, {
          slotKey: key,
          date: ex.date,
          timeSlot: ex.timeSlot,
          exams: [],
        });
      }
      map.get(key).exams.push(ex);
    });
    return [...map.values()];
  }, [exams]);

  const [selectedSlotKey, setSelectedSlotKey] = useState(
    () => slotGroups[1]?.slotKey || slotGroups[0]?.slotKey || ''
  );

  const currentSlotGroup =
    slotGroups.find((g) => g.slotKey === selectedSlotKey) || slotGroups[0];

  const [selectedExamIds, setSelectedExamIds] = useState(() =>
    currentSlotGroup ? currentSlotGroup.exams.map((e) => e.id) : []
  );
  const [selectedRoomIds, setSelectedRoomIds] = useState(() =>
    ['room-e', 'room-f', 'room-a', 'room-b']
  );

  const [running, setRunning] = useState(false);
  const [allocationReport, setAllocationReport] = useState(null);
  const [validationReport, setValidationReport] = useState(null);

  const handleSlotChange = (nextKey) => {
    setSelectedSlotKey(nextKey);
    const group = slotGroups.find((g) => g.slotKey === nextKey);
    setSelectedExamIds(group ? group.exams.map((e) => e.id) : []);
    setAllocationReport(null);
    setValidationReport(null);
  };

  const toggleExam = (examId) => {
    setSelectedExamIds((prev) =>
      prev.includes(examId) ? prev.filter((id) => id !== examId) : [...prev, examId]
    );
    setValidationReport(null);
  };

  const toggleRoom = (roomId) => {
    setSelectedRoomIds((prev) =>
      prev.includes(roomId) ? prev.filter((id) => id !== roomId) : [...prev, roomId]
    );
    setValidationReport(null);
  };

  const activeSelectedExams = useMemo(
    () => (currentSlotGroup?.exams || []).filter((e) => selectedExamIds.includes(e.id)),
    [currentSlotGroup, selectedExamIds]
  );

  const selectedRoomObjects = useMemo(
    () => rooms.filter((r) => selectedRoomIds.includes(r.id) && r.status !== 'Unavailable'),
    [rooms, selectedRoomIds]
  );

  const totalSelectedStudents = useMemo(
    () => activeSelectedExams.reduce((sum, e) => sum + e.studentCount, 0),
    [activeSelectedExams]
  );

  const totalAvailableSeats = useMemo(
    () => selectedRoomObjects.reduce((sum, r) => sum + getRoomAvailableSeatCount(r), 0),
    [selectedRoomObjects]
  );

  const capacitySufficient =
    totalSelectedStudents > 0 && totalAvailableSeats >= totalSelectedStudents;

  const existingSlotData = allocationsBySlot[selectedSlotKey] || null;

  const getExpectedStudentsForExams = (examList) => {
    const list = [];
    examList.forEach((ex) => {
      if (ex.assignedRollNumbers) {
        ex.assignedRollNumbers.forEach((roll) => {
          const st = students.find((s) => s.rollNumber === roll);
          if (st) list.push(st);
        });
      } else {
        students.filter((s) => s.branch === ex.branch).forEach((s) => list.push(s));
      }
    });
    return list;
  };

  const handleGenerate = async () => {
    if (activeSelectedExams.length === 0) {
      addToast('Select at least one exam to allocate.', 'error');
      return;
    }
    if (selectedRoomObjects.length === 0) {
      addToast('Select at least one available room.', 'error');
      return;
    }

    // Check duplicate registrations in same slot
    const conflicts = detectTimeSlotConflicts(students, activeSelectedExams);
    if (conflicts.length > 0) {
      addToast(
        `Blocked: ${conflicts.length} student(s) have duplicate exam registrations in this slot.`,
        'error'
      );
      setAllocationReport({
        success: false,
        error: `Duplicate exam registrations detected for ${conflicts
          .map((c) => c.rollNumber)
          .join(', ')}.`,
      });
      return;
    }

    setRunning(true);
    setValidationReport(null);

    const payload = {
      slotKey: selectedSlotKey,
      date: currentSlotGroup.date,
      timeSlot: currentSlotGroup.timeSlot,
      exams: activeSelectedExams,
      roomIds: selectedRoomObjects.map((r) => r.id),
      strategy:
        activeSelectedExams.length <= 2 ? 'checkerboard' : 'backend-constraint-solver',
    };

    const apiRes = await allocationService.generateAllocation(payload);

    if (apiRes.ok && apiRes.data?.assignments) {
      const validation = apiRes.data.validation || validateSeatingArrangement({
        assignments: apiRes.data.assignments,
        rooms,
        expectedStudents: getExpectedStudentsForExams(activeSelectedExams),
      });
      setAllocationsBySlot((prev) => ({
        ...prev,
        [selectedSlotKey]: {
          slotKey: selectedSlotKey,
          date: currentSlotGroup.date,
          timeSlot: currentSlotGroup.timeSlot,
          status: 'Draft',
          strategy: apiRes.data.strategy || payload.strategy,
          selectedRoomIds: selectedRoomObjects.map((r) => r.id),
          assignments: apiRes.data.assignments,
          unallocatedStudents: apiRes.data.unallocatedStudents || [],
        },
      }));
      setAllocationReport({
        success: true,
        strategy: apiRes.data.strategy || 'Backend Constraint Solver',
        allocatedCount: apiRes.data.assignments.length,
        seatsUsed: apiRes.data.assignments.length,
        unallocatedCount: (apiRes.data.unallocatedStudents || []).length,
      });
      setValidationReport(validation);
      addToast('Allocation generated via backend solver.', 'success');
      setRunning(false);
      return;
    }

    if (!apiRes.isNetworkError && apiRes.error) {
      setAllocationReport({
        success: false,
        error: apiRes.error,
        allocatedCount: 0,
        seatsUsed: 0,
        unallocatedCount: totalSelectedStudents,
      });
      addToast(apiRes.error, 'error');
      setRunning(false);
      return;
    }

    // Frontend fallback: checkerboard for <= 2 branches; 3+ branches requires backend solver
    if (activeSelectedExams.length > 2) {
      setAllocationReport({
        success: false,
        error:
          '3 or more branches selected in this time slot. Per allocation policy, multi-branch constraint solving requires the backend solver (POST /api/allocations/generate), which is currently offline in Demo Mode.',
        allocatedCount: 0,
        seatsUsed: 0,
        unallocatedCount: totalSelectedStudents,
      });
      addToast('Multi-branch (3+) allocation requires backend constraint solver.', 'warning');
      setRunning(false);
      return;
    }

    const studentsByBranch = {};
    activeSelectedExams.forEach((ex) => {
      studentsByBranch[ex.branch] = ex.assignedRollNumbers
        ? students.filter((s) => ex.assignedRollNumbers.includes(s.rollNumber))
        : students.filter((s) => s.branch === ex.branch);
    });

    const result = generateCheckerboardAllocation({
      examsInSlot: activeSelectedExams,
      studentsByBranch,
      selectedRooms: selectedRoomObjects,
      slotKey: selectedSlotKey,
    });

    const expectedStudents = getExpectedStudentsForExams(activeSelectedExams);
    const validation = validateSeatingArrangement({
      assignments: result.assignments,
      rooms,
      expectedStudents,
    });

    setAllocationsBySlot((prev) => ({
      ...prev,
      [selectedSlotKey]: {
        slotKey: selectedSlotKey,
        date: currentSlotGroup.date,
        timeSlot: currentSlotGroup.timeSlot,
        status: 'Draft',
        strategy: result.strategy,
        selectedRoomIds: selectedRoomObjects.map((r) => r.id),
        assignments: result.assignments,
        unallocatedStudents: result.unallocatedStudents,
      },
    }));

    setAllocationReport({
      success: result.success && validation.isValid,
      strategy: result.strategy,
      allocatedCount: result.allocatedCount,
      seatsUsed: result.seatsUsed,
      unallocatedCount: result.unallocatedStudents.length,
      error: result.success
        ? null
        : `${result.unallocatedStudents.length} student(s) could not be allocated due to insufficient checkerboard seats.`,
    });
    setValidationReport(validation);

    addToast(
      result.success
        ? `Allocated ${result.allocatedCount} students using ${result.strategy}.`
        : 'Partial allocation generated — check capacity warnings.',
      result.success ? 'success' : 'warning'
    );
    setRunning(false);
  };

  const handleValidate = async () => {
    if (!existingSlotData || existingSlotData.assignments.length === 0) {
      addToast('Generate an allocation for this slot before validating.', 'warning');
      return;
    }

    await allocationService.validateAllocation({
      slotKey: selectedSlotKey,
      assignments: existingSlotData.assignments,
    });

    const expected = getExpectedStudentsForExams(activeSelectedExams);
    const report = validateSeatingArrangement({
      assignments: existingSlotData.assignments,
      rooms,
      expectedStudents: expected,
    });
    setValidationReport(report);
    addToast(
      report.isValid
        ? 'All seating constraints passed validation!'
        : 'Validation found constraint issues. Publishing is blocked.',
      report.isValid ? 'success' : 'error'
    );
  };

  const handlePublishFromEngine = async () => {
    const expected = getExpectedStudentsForExams(activeSelectedExams);
    const report = validateSeatingArrangement({
      assignments: existingSlotData?.assignments || [],
      rooms,
      expectedStudents: expected,
    });
    setValidationReport(report);

    if (!report.isValid) {
      addToast('Cannot publish: resolve all validation errors first.', 'error');
      return;
    }

    const pubRes = await allocationService.publishAllocation({ slotKey: selectedSlotKey });
    if (!pubRes.ok && !pubRes.isNetworkError && pubRes.error) {
      addToast(pubRes.error, 'error');
      return;
    }

    setAllocationsBySlot((prev) => ({
      ...prev,
      [selectedSlotKey]: {
        ...prev[selectedSlotKey],
        status: 'Published',
      },
    }));

    setExams((prev) =>
      prev.map((ex) =>
        activeSelectedExams.some((sel) => sel.id === ex.id)
          ? { ...ex, status: 'Published' }
          : ex
      )
    );

    addNotification(
      `Seating Published: ${currentSlotGroup.date}`,
      `${currentSlotGroup.timeSlot} seating chart is now visible to students.`
    );
    addToast('Seating chart published and made live for students!', 'success');
  };

  const allocatedRoomsInSlot = useMemo(() => {
    if (!existingSlotData) return [];
    const names = [...new Set(existingSlotData.assignments.map((a) => a.roomName))];
    return rooms.filter((r) => names.includes(r.name));
  }, [existingSlotData, rooms]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Automatic Seat Allocation Engine</h1>
          <p className="page-subtitle">
            Generate checkerboard seating for 2-branch slots or dispatch 3+ branches to the
            backend constraint solver.
          </p>
        </div>
        <button
          type="button"
          className="btn btn-outline"
          onClick={onNavigateCharts}
        >
          View Seating Charts
        </button>
      </div>

      <div className="grid-allocation">
        {/* Configuration Panel */}
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">1. Allocation Configuration</h3>
          </div>
          <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
            <div className="form-group">
              <label className="form-label">Exam Time Slot</label>
              <select
                className="form-select"
                value={selectedSlotKey}
                onChange={(e) => handleSlotChange(e.target.value)}
              >
                {slotGroups.map((group) => (
                  <option key={group.slotKey} value={group.slotKey}>
                    {group.date} — {group.timeSlot}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <div className="form-label" style={{ marginBottom: 8 }}>
                Subjects in Selected Slot ({activeSelectedExams.length} selected)
              </div>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                {(currentSlotGroup?.exams || []).map((ex) => (
                  <label
                    key={ex.id}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                      padding: '9px 12px',
                      border: '1px solid var(--color-border)',
                      borderRadius: 'var(--radius-sm)',
                      cursor: 'pointer',
                    }}
                  >
                    <span style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                      <input
                        type="checkbox"
                        checked={selectedExamIds.includes(ex.id)}
                        onChange={() => toggleExam(ex.id)}
                      />
                      <span style={{ fontWeight: 600 }}>{ex.subject}</span>
                      <StatusBadge status={ex.branch} />
                    </span>
                    <span style={{ fontSize: 12.5, color: 'var(--color-text-secondary)' }}>
                      {ex.studentCount}
                    </span>
                  </label>
                ))}
              </div>
            </div>

            <div>
              <div className="form-label" style={{ marginBottom: 8 }}>
                Available Rooms ({selectedRoomObjects.length} selected)
              </div>
              <div
                style={{
                  display: 'flex',
                  flexDirection: 'column',
                  gap: 6,
                  maxHeight: 240,
                  overflowY: 'auto',
                }}
              >
                {rooms.map((room) => {
                  const avail = getRoomAvailableSeatCount(room);
                  const isDisabled = room.status === 'Unavailable';
                  return (
                    <label
                      key={room.id}
                      style={{
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'space-between',
                        padding: '8px 10px',
                        border: '1px solid var(--color-border)',
                        borderRadius: 'var(--radius-sm)',
                        opacity: isDisabled ? 0.55 : 1,
                        cursor: isDisabled ? 'not-allowed' : 'pointer',
                      }}
                    >
                      <span style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <input
                          type="checkbox"
                          disabled={isDisabled}
                          checked={!isDisabled && selectedRoomIds.includes(room.id)}
                          onChange={() => toggleRoom(room.id)}
                        />
                        <span style={{ fontWeight: 500 }}>{room.name}</span>
                      </span>
                      <span style={{ fontSize: 12, color: 'var(--color-text-secondary)' }}>
                        {isDisabled ? 'Unavailable' : `${avail} seats`}
                      </span>
                    </label>
                  );
                })}
              </div>
            </div>

            <button
              type="button"
              className="btn btn-primary btn-lg"
              onClick={handleGenerate}
              disabled={running}
            >
              <Cpu size={18} />
              {running ? 'Generating Allocation...' : 'Generate Seat Allocation'}
            </button>
          </div>
        </div>

        {/* Capacity, Output & Validation Panel */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
          <div className="card">
            <div className="card-header">
              <div>
                <h3 className="card-title">2. Capacity &amp; Readiness Summary</h3>
                <p className="card-subtitle">
                  Strategy:{' '}
                  {activeSelectedExams.length <= 2
                    ? 'Checkerboard Pattern (Horizontal & Vertical Separation)'
                    : 'Backend Constraint Solver (3+ Branches)'}
                </p>
              </div>
              <StatusBadge
                status={capacitySufficient ? 'Sufficient' : 'Insufficient'}
                label={capacitySufficient ? 'Sufficient capacity' : 'Insufficient capacity'}
              />
            </div>

            <div className="card-body">
              <div className="grid-3">
                <div className="card" style={{ padding: 14, boxShadow: 'none' }}>
                  <div className="slip-field-label">Total Students</div>
                  <div style={{ fontSize: 22, fontWeight: 700 }}>{totalSelectedStudents}</div>
                </div>
                <div className="card" style={{ padding: 14, boxShadow: 'none' }}>
                  <div className="slip-field-label">Available Seats</div>
                  <div style={{ fontSize: 22, fontWeight: 700, color: 'var(--color-secondary)' }}>
                    {totalAvailableSeats}
                  </div>
                </div>
                <div className="card" style={{ padding: 14, boxShadow: 'none' }}>
                  <div className="slip-field-label">Selected Rooms</div>
                  <div style={{ fontSize: 13.5, fontWeight: 600, marginTop: 4 }}>
                    {selectedRoomObjects.map((r) => r.name).join(', ') || 'None'}
                  </div>
                </div>
              </div>

              {running && (
                <div style={{ marginTop: 16 }}>
                  <LoadingSpinner label="Computing optimal seat assignments..." />
                </div>
              )}

              {allocationReport && (
                <div
                  className={`alert ${
                    allocationReport.success ? 'alert-success' : 'alert-error'
                  }`}
                  style={{ marginTop: 16, flexDirection: 'column', gap: 8 }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600 }}>
                    {allocationReport.success ? (
                      <CheckCircle2 size={18} />
                    ) : (
                      <AlertTriangle size={18} />
                    )}
                    <span>
                      {allocationReport.success
                        ? `Allocation Successful (${allocationReport.strategy})`
                        : 'Allocation Issue Detected'}
                    </span>
                  </div>
                  {allocationReport.error && <div>{allocationReport.error}</div>}
                  <div style={{ display: 'flex', gap: 18, flexWrap: 'wrap', fontSize: 13 }}>
                    <span>
                      Students Allocated: <strong>{allocationReport.allocatedCount}</strong>
                    </span>
                    <span>
                      Seats Used: <strong>{allocationReport.seatsUsed}</strong>
                    </span>
                    <span>
                      Unallocated Students: <strong>{allocationReport.unallocatedCount}</strong>
                    </span>
                  </div>
                </div>
              )}
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <div>
                <h3 className="card-title">3. Constraint Validation &amp; Publishing</h3>
                <p className="card-subtitle">
                  Verify zero same-branch adjacency, no broken seats, and no duplicate assignments.
                </p>
              </div>
              <div className="toolbar-group">
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={handleValidate}
                  disabled={!existingSlotData}
                >
                  <ShieldCheck size={16} />
                  Validate Seating Arrangement
                </button>
                <button
                  type="button"
                  className="btn btn-success"
                  onClick={handlePublishFromEngine}
                  disabled={
                    !existingSlotData ||
                    (validationReport && !validationReport.isValid)
                  }
                >
                  <Send size={15} />
                  Publish Seating Chart
                </button>
              </div>
            </div>

            <div className="card-body">
              {validationReport ? (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                  <div
                    className={`alert ${
                      validationReport.isValid ? 'alert-success' : 'alert-error'
                    }`}
                  >
                    {validationReport.isValid ? (
                      <CheckCircle2 size={18} />
                    ) : (
                      <AlertTriangle size={18} />
                    )}
                    <span>
                      {validationReport.isValid
                        ? 'All constraints satisfied. Seating arrangement is safe to publish.'
                        : 'Constraint check failed. Publishing is blocked until violations are resolved.'}
                    </span>
                  </div>

                  <div className="grid-3">
                    <div className="card" style={{ padding: 12, boxShadow: 'none' }}>
                      <div className="slip-field-label">Adjacency Pairs Checked</div>
                      <div style={{ fontSize: 18, fontWeight: 700 }}>
                        {validationReport.adjacencyPairsChecked}
                      </div>
                    </div>
                    <div className="card" style={{ padding: 12, boxShadow: 'none' }}>
                      <div className="slip-field-label">Constraint Violations</div>
                      <div
                        style={{
                          fontSize: 18,
                          fontWeight: 700,
                          color:
                            validationReport.constraintViolations === 0
                              ? 'var(--color-success)'
                              : 'var(--color-error)',
                        }}
                      >
                        {validationReport.constraintViolations}
                      </div>
                    </div>
                    <div className="card" style={{ padding: 12, boxShadow: 'none' }}>
                      <div className="slip-field-label">Broken Seats Used</div>
                      <div style={{ fontSize: 18, fontWeight: 700 }}>
                        {validationReport.brokenSeatsUsed}
                      </div>
                    </div>
                    <div className="card" style={{ padding: 12, boxShadow: 'none' }}>
                      <div className="slip-field-label">Duplicate Seat Assignments</div>
                      <div style={{ fontSize: 18, fontWeight: 700 }}>
                        {validationReport.duplicateSeatAssignments}
                      </div>
                    </div>
                    <div className="card" style={{ padding: 12, boxShadow: 'none' }}>
                      <div className="slip-field-label">Unassigned Students</div>
                      <div style={{ fontSize: 18, fontWeight: 700 }}>
                        {validationReport.unassignedStudents}
                      </div>
                    </div>
                    <div className="card" style={{ padding: 12, boxShadow: 'none' }}>
                      <div className="slip-field-label">Slot Status</div>
                      <div style={{ marginTop: 4 }}>
                        <StatusBadge status={existingSlotData?.status || 'Pending'} />
                      </div>
                    </div>
                  </div>
                </div>
              ) : (
                <p style={{ color: 'var(--color-text-secondary)', fontSize: 13.5 }}>
                  {existingSlotData
                    ? `Current slot has ${existingSlotData.assignments.length} seat assignment(s) (${existingSlotData.status}). Click "Validate Seating Arrangement" to inspect constraint metrics.`
                    : 'No allocation generated for this time slot yet.'}
                </p>
              )}
            </div>
          </div>

          {allocatedRoomsInSlot.length > 0 && (
            <div className="card">
              <div className="card-header">
                <div>
                  <h3 className="card-title">4. Emergency Room Cancellation &amp; Reallocation</h3>
                  <p className="card-subtitle">
                    Handle last-minute room unavailability (e.g., waterlogging) and preview moved
                    students before confirming.
                  </p>
                </div>
              </div>
              <div className="card-body" style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
                {allocatedRoomsInSlot.map((room) => (
                  <button
                    key={room.id}
                    type="button"
                    className="btn btn-danger-outline btn-sm"
                    onClick={() => onTriggerRoomCancellation(room)}
                  >
                    <Building2 size={14} />
                    Mark {room.name} Unavailable
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
