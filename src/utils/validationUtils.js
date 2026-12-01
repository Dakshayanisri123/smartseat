import { formatSeatId } from './allocationUtils.js';

/**
 * Validates a set of seat assignments for a given exam time slot against rooms and expected students.
 */
export function validateSeatingArrangement({
  assignments = [],
  rooms = [],
  expectedStudents = [],
}) {
  const roomMap = new Map(rooms.map((r) => [r.name, r]));
  const seatAssignmentsByRoom = new Map();
  const seenSeatKeys = new Set();
  const seenStudentRolls = new Set();

  let duplicateSeatAssignments = 0;
  let duplicateStudentAssignments = 0;
  let brokenSeatsUsed = 0;
  let unavailableRoomAssignments = 0;

  assignments.forEach((a) => {
    const seatKey = `${a.roomName}::${a.seatId}`;
    if (seenSeatKeys.has(seatKey)) {
      duplicateSeatAssignments += 1;
    }
    seenSeatKeys.add(seatKey);

    if (seenStudentRolls.has(a.rollNumber)) {
      duplicateStudentAssignments += 1;
    }
    seenStudentRolls.add(a.rollNumber);

    const room = roomMap.get(a.roomName);
    if (!room || room.status === 'Unavailable') {
      unavailableRoomAssignments += 1;
    } else {
      const broken = new Set(room.brokenSeats || []);
      const blocked = new Set(room.blockedSeats || []);
      if (broken.has(a.seatId) || blocked.has(a.seatId)) {
        brokenSeatsUsed += 1;
      }
    }

    if (!seatAssignmentsByRoom.has(a.roomName)) {
      seatAssignmentsByRoom.set(a.roomName, new Map());
    }
    seatAssignmentsByRoom.get(a.roomName).set(`${a.row}-${a.col}`, a);
  });

  // Check horizontal and vertical adjacency pairs inside each room
  let adjacencyPairsChecked = 0;
  let constraintViolations = 0;
  const violationDetails = [];

  seatAssignmentsByRoom.forEach((coordMap, roomName) => {
    const room = roomMap.get(roomName);
    if (!room) return;
    for (let r = 1; r <= room.rows; r += 1) {
      for (let c = 1; c <= room.cols; c += 1) {
        const current = coordMap.get(`${r}-${c}`);
        if (!current) continue;

        // Right neighbor
        const right = coordMap.get(`${r}-${c + 1}`);
        if (right) {
          adjacencyPairsChecked += 1;
          if (right.branch === current.branch) {
            constraintViolations += 1;
            violationDetails.push(
              `${roomName}: ${formatSeatId(roomName, r, c)} & ${formatSeatId(roomName, r, c + 1)} (${current.branch})`
            );
          }
        }

        // Bottom neighbor
        const bottom = coordMap.get(`${r + 1}-${c}`);
        if (bottom) {
          adjacencyPairsChecked += 1;
          if (bottom.branch === current.branch) {
            constraintViolations += 1;
            violationDetails.push(
              `${roomName}: ${formatSeatId(roomName, r, c)} & ${formatSeatId(roomName, r + 1, c)} (${current.branch})`
            );
          }
        }
      }
    }
  });

  const unassignedStudents = expectedStudents.filter(
    (st) => !seenStudentRolls.has(st.rollNumber)
  ).length;

  const isValid =
    constraintViolations === 0 &&
    brokenSeatsUsed === 0 &&
    duplicateSeatAssignments === 0 &&
    duplicateStudentAssignments === 0 &&
    unavailableRoomAssignments === 0 &&
    unassignedStudents === 0 &&
    assignments.length > 0;

  return {
    isValid,
    adjacencyPairsChecked,
    constraintViolations,
    violationDetails: violationDetails.slice(0, 10),
    brokenSeatsUsed,
    duplicateSeatAssignments: duplicateSeatAssignments + duplicateStudentAssignments,
    unavailableRoomAssignments,
    unassignedStudents,
  };
}

/**
 * Validates imported student rows (from CSV or Excel).
 */
export function validateImportedStudents(rows, existingStudents = []) {
  const validBranches = new Set(['CSE', 'ECE', 'ME', 'Civil']);
  const seenRolls = new Set(existingStudents.map((s) => String(s.rollNumber).trim()));
  const validRows = [];
  const errors = [];

  rows.forEach((raw, index) => {
    const rowNum = index + 2; // 1-indexed header + row
    const rollNumber = String(raw.rollNumber ?? raw['Roll Number'] ?? raw.roll_number ?? '').trim();
    const name = String(raw.name ?? raw.Name ?? '').trim();
    const branch = String(raw.branch ?? raw.Branch ?? '').trim();
    const yearRaw = String(raw.year ?? raw.Year ?? '').trim();
    const examSubject = String(
      raw.examSubject ?? raw['Exam Subject'] ?? raw.subject ?? ''
    ).trim();

    if (!rollNumber) {
      errors.push(`Row ${rowNum}: Missing Roll Number.`);
      return;
    }
    if (!name) {
      errors.push(`Row ${rowNum} (${rollNumber}): Missing Student Name.`);
      return;
    }
    if (!validBranches.has(branch)) {
      errors.push(
        `Row ${rowNum} (${rollNumber}): Invalid branch "${branch}". Expected CSE, ECE, ME, or Civil.`
      );
      return;
    }
    const year = Number(yearRaw);
    if (!Number.isInteger(year) || year < 1 || year > 4) {
      errors.push(`Row ${rowNum} (${rollNumber}): Year must be 1, 2, 3, or 4.`);
      return;
    }
    if (seenRolls.has(rollNumber)) {
      errors.push(`Row ${rowNum} (${rollNumber}): Duplicate Roll Number.`);
      return;
    }

    seenRolls.add(rollNumber);
    validRows.push({
      id: `stu-${rollNumber}`,
      rollNumber,
      name,
      branch,
      year,
      examSubject: examSubject || (branch === 'CSE' ? 'Data Structures' : branch === 'ECE' ? 'Signals' : branch === 'ME' ? 'Thermodynamics' : 'Surveying'),
    });
  });

  return { validRows, errors };
}

/**
 * Detects students registered for multiple exams in the exact same time slot.
 */
export function detectTimeSlotConflicts(students, exams) {
  const examsBySlot = new Map();
  exams.forEach((exam) => {
    const key = `${exam.date}__${exam.timeSlot}`;
    if (!examsBySlot.has(key)) examsBySlot.set(key, []);
    examsBySlot.get(key).push(exam);
  });

  const conflicts = [];
  examsBySlot.forEach((slotExams, slotKey) => {
    if (slotExams.length < 2) return;
    const assignedCounts = new Map();
    slotExams.forEach((exam) => {
      const registered = exam.assignedRollNumbers
        ? exam.assignedRollNumbers
        : students.filter((s) => s.branch === exam.branch).map((s) => s.rollNumber);
      registered.forEach((roll) => {
        if (!assignedCounts.has(roll)) assignedCounts.set(roll, []);
        assignedCounts.get(roll).push(exam.subject);
      });
    });

    assignedCounts.forEach((subjects, rollNumber) => {
      if (subjects.length > 1) {
        conflicts.push({
          rollNumber,
          slotKey,
          subjects,
        });
      }
    });
  });

  return conflicts;
}
