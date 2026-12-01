import React, { useMemo } from 'react';
import {
  Users,
  Building2,
  Armchair,
  CalendarCheck,
  CheckCircle2,
  UserX,
  AlertTriangle,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  PieChart,
  Pie,
  Cell,
  Legend,
} from 'recharts';
import StatCard from '../common/StatCard';
import { getRoomAvailableSeatCount } from '../../utils/allocationUtils';

const BRANCH_COLORS = {
  CSE: '#2563eb',
  ECE: '#7c3aed',
  ME: '#ea580c',
  Civil: '#16a34a',
};

export default function TeacherOverview({
  students,
  rooms,
  exams,
  allocationsBySlot,
  onNavigateTab,
}) {
  const metrics = useMemo(() => {
    const totalPhysicalSeats = rooms.reduce((sum, r) => sum + r.rows * r.cols, 0);
    const unavailableRooms = rooms.filter((r) => r.status === 'Unavailable').length;

    const slotList = Object.values(allocationsBySlot);
    const completedSlots = slotList.filter((s) => s.assignments.length > 0).length;

    const allocatedStudentSet = new Set();
    slotList.forEach((slot) => {
      slot.assignments.forEach((a) => allocatedStudentSet.add(a.rollNumber));
    });

    const unallocatedStudents = Math.max(0, students.length - allocatedStudentSet.size);

    return {
      totalStudents: students.length,
      totalRooms: rooms.length,
      totalPhysicalSeats,
      examsScheduled: exams.length,
      allocationsCompleted: completedSlots,
      unallocatedStudents,
      unavailableRooms,
    };
  }, [students, rooms, exams, allocationsBySlot]);

  const branchChartData = useMemo(() => {
    const counts = { CSE: 0, ECE: 0, ME: 0, Civil: 0 };
    students.forEach((s) => {
      counts[s.branch] = (counts[s.branch] || 0) + 1;
    });
    return Object.entries(counts).map(([branch, count]) => ({
      branch,
      students: count,
      fill: BRANCH_COLORS[branch] || '#4338ca',
    }));
  }, [students]);

  const roomUtilData = useMemo(() => {
    const firstPublishedSlot = Object.values(allocationsBySlot).find(
      (s) => s.assignments.length > 0
    );
    const countByRoom = new Map();
    firstPublishedSlot?.assignments.forEach((a) => {
      countByRoom.set(a.roomName, (countByRoom.get(a.roomName) || 0) + 1);
    });

    return rooms.map((room) => {
      const capacity = getRoomAvailableSeatCount(room);
      const occupied = countByRoom.get(room.name) || 0;
      const pct = capacity > 0 ? Math.round((occupied / capacity) * 100) : 0;
      return {
        name: room.name,
        Capacity: capacity,
        Occupied: occupied,
        Utilization: pct,
      };
    });
  }, [rooms, allocationsBySlot]);

  const examCountData = useMemo(
    () =>
      exams.map((e) => ({
        name: e.subject,
        students: e.studentCount,
        branch: e.branch,
      })),
    [exams]
  );

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Exam Cell Overview</h1>
          <p className="page-subtitle">
            Real-time snapshot of registered candidates, hall capacities, and seat allocations.
          </p>
        </div>
        <div className="toolbar-group">
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => onNavigateTab('rooms')}
          >
            Manage Rooms
          </button>
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => onNavigateTab('allocation')}
          >
            Open Allocation Engine
          </button>
        </div>
      </div>

      <div className="stats-grid">
        <StatCard
          label="Total Registered Students"
          value={metrics.totalStudents}
          hint="CSE: 220 • ECE: 200 • ME: 180 • Civil: 160"
          icon={Users}
          tone="primary"
        />
        <StatCard
          label="Total Rooms"
          value={metrics.totalRooms}
          hint={`${metrics.totalRooms - metrics.unavailableRooms} active halls`}
          icon={Building2}
          tone="indigo"
        />
        <StatCard
          label="Total Physical Seats"
          value={metrics.totalPhysicalSeats}
          hint="Across all 8 examination halls"
          icon={Armchair}
          tone="success"
        />
        <StatCard
          label="Exams Scheduled"
          value={metrics.examsScheduled}
          hint="Across 3 examination time slots"
          icon={CalendarCheck}
          tone="indigo"
        />
        <StatCard
          label="Allocations Completed"
          value={metrics.allocationsCompleted}
          hint="Time slots with generated seating"
          icon={CheckCircle2}
          tone="success"
        />
        <StatCard
          label="Unallocated Students"
          value={metrics.unallocatedStudents}
          hint="ME & Civil Day 1 Afternoon pending"
          icon={UserX}
          tone={metrics.unallocatedStudents > 0 ? 'warning' : 'success'}
        />
        <StatCard
          label="Unavailable Rooms"
          value={metrics.unavailableRooms}
          hint={metrics.unavailableRooms === 0 ? 'All rooms operational' : 'Reallocation check needed'}
          icon={AlertTriangle}
          tone={metrics.unavailableRooms > 0 ? 'error' : 'neutral'}
        />
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <div>
              <h3 className="card-title">Students by Branch</h3>
              <p className="card-subtitle">Total 760 registered candidates across 4 branches</p>
            </div>
          </div>
          <div className="card-body" style={{ height: 300 }}>
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={branchChartData}
                  dataKey="students"
                  nameKey="branch"
                  cx="50%"
                  cy="50%"
                  innerRadius={58}
                  outerRadius={96}
                  paddingAngle={3}
                  label={({ branch, students: val }) => `${branch}: ${val}`}
                >
                  {branchChartData.map((entry) => (
                    <Cell key={entry.branch} fill={entry.fill} />
                  ))}
                </Pie>
                <Tooltip />
                <Legend />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h3 className="card-title">Room Capacity Utilization</h3>
              <p className="card-subtitle">Active slot seat occupancy vs total capacity</p>
            </div>
          </div>
          <div className="card-body" style={{ height: 300 }}>
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={roomUtilData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="name" fontSize={12} />
                <YAxis fontSize={12} />
                <Tooltip />
                <Legend />
                <Bar dataKey="Capacity" fill="#cbd5e1" radius={[4, 4, 0, 0]} />
                <Bar dataKey="Occupied" fill="#4338ca" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h3 className="card-title">Exam-wise Student Count</h3>
            <p className="card-subtitle">Candidate enrollment across scheduled examinations</p>
          </div>
        </div>
        <div className="card-body" style={{ height: 290 }}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={examCountData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
              <XAxis dataKey="name" fontSize={12} />
              <YAxis fontSize={12} />
              <Tooltip />
              <Bar dataKey="students" name="Students Enrolled" fill="#0f2557" radius={[5, 5, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>
    </div>
  );
}
