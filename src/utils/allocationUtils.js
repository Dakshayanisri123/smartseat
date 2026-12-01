/**
 * Seat ID helper: e.g., Hall A Row 1 Col 1 -> "A-1-1", Room C Row 2 Col 3 -> "C-2-3"
 */
export function getRoomCode(roomName) {
  const parts = String(roomName || '').trim().split(/\s+/);
  return parts[parts.length - 1] || 'R';
}

export function formatSeatId(roomName, row, col) {
  return `${getRoomCode(roomName)}-${row}-${col}`;
}

export function buildRoomSeatMap(room) {
  const blockedSet = new Set(room.brokenSeats || []);
  const manualBlockedSet = new Set(room.blockedSeats || []);
  const seats = [];

  for (let r = 1; r <= room.rows; r += 1) {
    for (let c = 1; c <= room.cols; c += 1) {
      const seatId = formatSeatId(room.name, r, c);
      let status = 'Available';
      if (blockedSet.has(seatId)) status = 'Broken';
      else if (manualBlockedSet.has(seatId)) status = 'Blocked';

      seats.push({
        seatId,
        row: r,
        col: c,
        status,
      });
    }
  }
  return seats;
}

export function getRoomAvailableSeatCount(room) {
  if (room.status === 'Unavailable') return 0;
  const brokenCount = (room.brokenSeats || []).length;
  const blockedCount = (room.blockedSeats || []).length;
  return Math.max(0, room.rows * room.cols - brokenCount - blockedCount);
}

/**
 * Checkerboard allocation engine for 2 branches.
 * Guarantees no two students from the same branch sit horizontally or vertically adjacent.
 * Color 0: (row + col) % 2 === 0 -> branchA
 * Color 1: (row + col) % 2 === 1 -> branchB
 */
export function generateCheckerboardAllocation({
  examsInSlot,
  studentsByBranch,
  selectedRooms,
  slotKey,
}) {
  if (examsInSlot.length === 0) {
    return {
      success: false,
      error: 'No exams selected for this time slot.',
      assignments: [],
      unallocatedStudents: [],
    };
  }

  if (examsInSlot.length > 2) {
    return {
      success: false,
      requiresBackendSolver: true,
      error:
        'Three or more branches in the same time slot require the backend constraint solver (POST /api/allocations/generate).',
      assignments: [],
      unallocatedStudents: [],
    };
  }

  const activeRooms = selectedRooms.filter((r) => r.status !== 'Unavailable');
  if (activeRooms.length === 0) {
    return {
      success: false,
      error: 'No available rooms selected.',
      assignments: [],
      unallocatedStudents: [],
    };
  }

  const examA = examsInSlot[0];
  const examB = examsInSlot[1] || null;

  const queueA = [...(studentsByBranch[examA.branch] || [])];
  const queueB = examB ? [...(studentsByBranch[examB.branch] || [])] : [];

  const evenSeats = [];
  const oddSeats = [];

  activeRooms.forEach((room) => {
    const broken = new Set(room.brokenSeats || []);
    const blocked = new Set(room.blockedSeats || []);
    for (let r = 1; r <= room.rows; r += 1) {
      for (let c = 1; c <= room.cols; c += 1) {
        const seatId = formatSeatId(room.name, r, c);
        if (broken.has(seatId) || blocked.has(seatId)) continue;
        const entry = {
          roomId: room.id,
          roomName: room.name,
          seatId,
          row: r,
          col: c,
        };
        if ((r + c) % 2 === 0) {
          evenSeats.push(entry);
        } else {
          oddSeats.push(entry);
        }
      }
    }
  });

  // Assign branchA to even checkerboard seats, branchB to odd checkerboard seats
  const assignments = [];
  let idxA = 0;
  let idxB = 0;

  for (const seat of evenSeats) {
    if (idxA >= queueA.length) break;
    const student = queueA[idxA++];
    assignments.push({
      slotKey,
      examId: examA.id,
      subject: examA.subject,
      date: examA.date,
      time: examA.shortTime || examA.timeSlot,
      roomId: seat.roomId,
      roomName: seat.roomName,
      seatId: seat.seatId,
      row: seat.row,
      col: seat.col,
      rollNumber: student.rollNumber,
      studentName: student.name,
      branch: student.branch,
    });
  }

  if (examB) {
    for (const seat of oddSeats) {
      if (idxB >= queueB.length) break;
      const student = queueB[idxB++];
      assignments.push({
        slotKey,
        examId: examB.id,
        subject: examB.subject,
        date: examB.date,
        time: examB.shortTime || examB.timeSlot,
        roomId: seat.roomId,
        roomName: seat.roomName,
        seatId: seat.seatId,
        row: seat.row,
        col: seat.col,
        rollNumber: student.rollNumber,
        studentName: student.name,
        branch: student.branch,
      });
    }
  }

  const unallocatedStudents = [
    ...queueA.slice(idxA).map((s) => ({ ...s, examId: examA.id, subject: examA.subject })),
    ...(examB
      ? queueB.slice(idxB).map((s) => ({ ...s, examId: examB.id, subject: examB.subject }))
      : []),
  ];

  return {
    success: unallocatedStudents.length === 0,
    strategy: examB ? 'Checkerboard (2-Branch)' : 'Checkerboard (Single-Branch Alternating)',
    assignments,
    unallocatedStudents,
    allocatedCount: assignments.length,
    seatsUsed: assignments.length,
    totalStudents: queueA.length + queueB.length,
  };
}
