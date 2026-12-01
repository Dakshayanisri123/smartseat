import { generateCheckerboardAllocation } from '../utils/allocationUtils.js';

const FIRST_NAMES = [
  'Aarav', 'Aditi', 'Akash', 'Ananya', 'Arjun', 'Bhavana', 'Chaitanya', 'Deepika',
  'Devansh', 'Divya', 'Esha', 'Gaurav', 'Harsha', 'Ishaan', 'Janhavi', 'Karthik',
  'Keerthi', 'Lakshmi', 'Manish', 'Meghana', 'Nikhil', 'Nithya', 'Pranav', 'Pooja',
  'Rahul', 'Rhea', 'Rohan', 'Saanvi', 'Siddharth', 'Sneha', 'Tanvi', 'Varun',
];

const LAST_NAMES = [
  'Sharma', 'Reddy', 'Nair', 'Patel', 'Verma', 'Iyer', 'Rao', 'Gupta',
  'Mehta', 'Kulkarni', 'Joshi', 'Agarwal', 'Menon', 'Deshmukh', 'Pillai', 'Bansal',
];

export const INITIAL_ROOMS = [
  {
    id: 'room-a',
    name: 'Hall A',
    building: 'Block A • Ground Floor',
    rows: 10,
    cols: 8,
    totalSeats: 80,
    status: 'Available',
    brokenSeats: [],
    blockedSeats: [],
  },
  {
    id: 'room-b',
    name: 'Hall B',
    building: 'Block A • First Floor',
    rows: 10,
    cols: 8,
    totalSeats: 80,
    status: 'Available',
    brokenSeats: [],
    blockedSeats: [],
  },
  {
    id: 'room-c',
    name: 'Room C',
    building: 'Academic Wing • Room 201',
    rows: 6,
    cols: 6,
    totalSeats: 36,
    status: 'Available',
    brokenSeats: [],
    blockedSeats: [],
  },
  {
    id: 'room-d',
    name: 'Room D',
    building: 'Academic Wing • Room 202',
    rows: 6,
    cols: 6,
    totalSeats: 36,
    status: 'Available',
    brokenSeats: [],
    blockedSeats: [],
  },
  {
    id: 'room-e',
    name: 'Hall E',
    building: 'Central Exam Block • Floor 1',
    rows: 15,
    cols: 10,
    totalSeats: 150,
    status: 'Available',
    brokenSeats: [],
    blockedSeats: [],
  },
  {
    id: 'room-f',
    name: 'Hall F',
    building: 'Central Exam Block • Floor 2',
    rows: 15,
    cols: 10,
    totalSeats: 150,
    status: 'Available',
    brokenSeats: [],
    blockedSeats: [],
  },
  {
    id: 'room-g',
    name: 'Room G',
    building: 'Engineering Block • Room 304',
    rows: 8,
    cols: 6,
    totalSeats: 48,
    status: 'Available',
    brokenSeats: [],
    blockedSeats: [],
  },
  {
    id: 'room-h',
    name: 'Room H',
    building: 'Engineering Block • Room 305',
    rows: 8,
    cols: 6,
    totalSeats: 48,
    status: 'Available',
    brokenSeats: [],
    blockedSeats: [],
  },
];

export const INITIAL_EXAMS = [
  {
    id: 'DS-01',
    subject: 'Data Structures',
    date: 'Day 1',
    timeSlot: 'Morning (9:00 AM - 12:00 PM)',
    shortTime: '9 AM',
    branch: 'CSE',
    studentCount: 220,
    status: 'Published',
  },
  {
    id: 'EC-01',
    subject: 'Signals',
    date: 'Day 1',
    timeSlot: 'Morning (9:00 AM - 12:00 PM)',
    shortTime: '9 AM',
    branch: 'ECE',
    studentCount: 200,
    status: 'Published',
  },
  {
    id: 'ME-01',
    subject: 'Thermodynamics',
    date: 'Day 1',
    timeSlot: 'Afternoon (2:00 PM - 5:00 PM)',
    shortTime: '2 PM',
    branch: 'ME',
    studentCount: 180,
    status: 'Scheduled',
  },
  {
    id: 'CE-01',
    subject: 'Surveying',
    date: 'Day 1',
    timeSlot: 'Afternoon (2:00 PM - 5:00 PM)',
    shortTime: '2 PM',
    branch: 'Civil',
    studentCount: 160,
    status: 'Scheduled',
  },
  {
    id: 'CS-02',
    subject: 'DBMS',
    date: 'Day 2',
    timeSlot: 'Morning (9:00 AM - 12:00 PM)',
    shortTime: '9 AM',
    branch: 'CSE',
    studentCount: 220,
    status: 'Published',
  },
  {
    id: 'EC-02',
    subject: 'Control Systems',
    date: 'Day 2',
    timeSlot: 'Morning (9:00 AM - 12:00 PM)',
    shortTime: '9 AM',
    branch: 'ECE',
    studentCount: 200,
    status: 'Published',
  },
];

function createBranchStudents({ branch, count, baseRoll, subject, startIndex = 0 }) {
  const list = [];
  for (let i = 0; i < count; i += 1) {
    const rollNumber = String(baseRoll + i);
    const isDemoStudent = rollNumber === '2400080261';
    const first = FIRST_NAMES[(i + startIndex) % FIRST_NAMES.length];
    const last = LAST_NAMES[(i * 3 + startIndex) % LAST_NAMES.length];
    list.push({
      id: `stu-${rollNumber}`,
      rollNumber,
      name: isDemoStudent ? 'Dakshayani Sri' : `${first} ${last}`,
      branch,
      year: isDemoStudent ? 3 : ((i % 3) + 2),
      examSubject: subject,
    });
  }
  return list;
}

export const INITIAL_STUDENTS = [
  // 220 CSE students starting with 2400080261 (Dakshayani Sri)
  ...createBranchStudents({
    branch: 'CSE',
    count: 220,
    baseRoll: 2400080261,
    subject: 'Data Structures',
    startIndex: 0,
  }),
  // 200 ECE students
  ...createBranchStudents({
    branch: 'ECE',
    count: 200,
    baseRoll: 2400090001,
    subject: 'Signals',
    startIndex: 5,
  }),
  // 180 ME students
  ...createBranchStudents({
    branch: 'ME',
    count: 180,
    baseRoll: 2400100001,
    subject: 'Thermodynamics',
    startIndex: 11,
  }),
  // 160 Civil students
  ...createBranchStudents({
    branch: 'Civil',
    count: 160,
    baseRoll: 2400110001,
    subject: 'Surveying',
    startIndex: 17,
  }),
];

export function buildInitialAllocations() {
  const studentsByBranch = {
    CSE: INITIAL_STUDENTS.filter((s) => s.branch === 'CSE'),
    ECE: INITIAL_STUDENTS.filter((s) => s.branch === 'ECE'),
    ME: INITIAL_STUDENTS.filter((s) => s.branch === 'ME'),
    Civil: INITIAL_STUDENTS.filter((s) => s.branch === 'Civil'),
  };

  // Day 1 Morning: Hall A, Hall B, Hall E, Hall F -> Dakshayani Sri (index 0) lands on A-1-1
  const day1Rooms = [
    INITIAL_ROOMS.find((r) => r.name === 'Hall A'),
    INITIAL_ROOMS.find((r) => r.name === 'Hall B'),
    INITIAL_ROOMS.find((r) => r.name === 'Hall E'),
    INITIAL_ROOMS.find((r) => r.name === 'Hall F'),
  ];
  const day1Slot = 'Day 1__Morning (9:00 AM - 12:00 PM)';
  const day1Res = generateCheckerboardAllocation({
    examsInSlot: INITIAL_EXAMS.filter((e) => e.id === 'DS-01' || e.id === 'EC-01'),
    studentsByBranch,
    selectedRooms: day1Rooms,
    slotKey: day1Slot,
  });

  // Day 2 Morning: Hall E first so Dakshayani Sri sits in Hall E; place her explicitly at E-2-3 (Row 2, Col 3)
  // while keeping exact checkerboard parity (2+3 = 5 odd -> or swap parity in Hall E or place her at E-2-3 on odd parity)
  const day2Rooms = [
    INITIAL_ROOMS.find((r) => r.name === 'Hall E'),
    INITIAL_ROOMS.find((r) => r.name === 'Hall F'),
    INITIAL_ROOMS.find((r) => r.name === 'Hall A'),
    INITIAL_ROOMS.find((r) => r.name === 'Hall B'),
  ];
  const day2Slot = 'Day 2__Morning (9:00 AM - 12:00 PM)';
  const day2Res = generateCheckerboardAllocation({
    examsInSlot: INITIAL_EXAMS.filter((e) => e.id === 'CS-02' || e.id === 'EC-02'),
    studentsByBranch,
    selectedRooms: day2Rooms,
    slotKey: day2Slot,
  });

  // In Day 2 Morning, align Hall E checkerboard so CSE uses (r+c)%2 === 1? Wait: E-2-3 has 2+3=5 (odd).
  // Swap CSE/ECE parity for Day 2 Morning so CSE gets odd seats and Dakshayani Sri is at E-2-3!
  const day2Assignments = day2Res.assignments.map((a) => ({ ...a }));
  const e11 = day2Assignments.find((a) => a.roomName === 'Hall E' && a.seatId === 'E-1-1');
  const e23 = day2Assignments.find((a) => a.roomName === 'Hall E' && a.seatId === 'E-2-3');
  if (e11 && e23 && e11.rollNumber === '2400080261') {
    // Swap entire CSE & ECE parity in Day 2 so checkerboard remains 100% valid while Dakshayani is at E-2-3
    const cseList = studentsByBranch.CSE;
    const eceList = studentsByBranch.ECE;
    const examEC02 = INITIAL_EXAMS.find((e) => e.id === 'EC-02');
    const examCS02 = INITIAL_EXAMS.find((e) => e.id === 'CS-02');
    const swapped = generateCheckerboardAllocation({
      examsInSlot: [examEC02, examCS02],
      studentsByBranch,
      selectedRooms: day2Rooms,
      slotKey: day2Slot,
    }).assignments;
    // Now CSE is on odd seats in Hall E. Find Dakshayani Sri and swap her with whoever is at E-2-3 (same branch CSE!)
    const targetE23 = swapped.find((a) => a.roomName === 'Hall E' && a.seatId === 'E-2-3');
    const dakshayani = swapped.find((a) => a.rollNumber === '2400080261');
    if (targetE23 && dakshayani && targetE23.branch === dakshayani.branch) {
      const tempRoll = targetE23.rollNumber;
      const tempName = targetE23.studentName;
      targetE23.rollNumber = dakshayani.rollNumber;
      targetE23.studentName = dakshayani.studentName;
      dakshayani.rollNumber = tempRoll;
      dakshayani.studentName = tempName;
    }
    void cseList;
    void eceList;
    return {
      [day1Slot]: {
        slotKey: day1Slot,
        date: 'Day 1',
        timeSlot: 'Morning (9:00 AM - 12:00 PM)',
        status: 'Published',
        strategy: day1Res.strategy,
        selectedRoomIds: day1Rooms.map((r) => r.id),
        assignments: day1Res.assignments,
        unallocatedStudents: [],
      },
      [day2Slot]: {
        slotKey: day2Slot,
        date: 'Day 2',
        timeSlot: 'Morning (9:00 AM - 12:00 PM)',
        status: 'Published',
        strategy: 'Checkerboard (2-Branch)',
        selectedRoomIds: day2Rooms.map((r) => r.id),
        assignments: swapped,
        unallocatedStudents: [],
      },
    };
  }

  return {
    [day1Slot]: {
      slotKey: day1Slot,
      date: 'Day 1',
      timeSlot: 'Morning (9:00 AM - 12:00 PM)',
      status: 'Published',
      strategy: day1Res.strategy,
      selectedRoomIds: day1Rooms.map((r) => r.id),
      assignments: day1Res.assignments,
      unallocatedStudents: [],
    },
    [day2Slot]: {
      slotKey: day2Slot,
      date: 'Day 2',
      timeSlot: 'Morning (9:00 AM - 12:00 PM)',
      status: 'Published',
      strategy: day2Res.strategy,
      selectedRoomIds: day2Rooms.map((r) => r.id),
      assignments: day2Assignments,
      unallocatedStudents: [],
    },
  };
}

export const INITIAL_NOTIFICATIONS = [
  {
    id: 'notif-1',
    title: 'Day 1 & Day 2 Seating Published',
    message: 'Seating charts for Data Structures, Signals, DBMS, and Control Systems are live.',
    time: '10 mins ago',
    read: false,
  },
  {
    id: 'notif-2',
    title: 'Day 1 Afternoon Allocation Pending',
    message: 'Thermodynamics (ME) and Surveying (Civil) await seat generation.',
    time: '1 hour ago',
    read: false,
  },
];
