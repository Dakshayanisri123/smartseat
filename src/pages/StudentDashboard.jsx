import React, { useState, useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useSmartSeat } from '../context/SmartSeatContext';
import StudentLayout from '../components/student/StudentLayout';
import StudentOverview from '../components/student/StudentOverview';
import ExamSchedule from '../components/student/ExamSchedule';
import SeatDetails from '../components/student/SeatDetails';
import SeatingGrid from '../components/student/SeatingGrid';

export default function StudentDashboard() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const {
    exams,
    rooms,
    publishedAssignments,
    notifications,
    markAllNotificationsRead,
    backendConnected,
  } = useSmartSeat();

  const [activeTab, setActiveTab] = useState('overview');
  const [globalSearch, setGlobalSearch] = useState('');
  const [selectedAssignment, setSelectedAssignment] = useState(null);
  const [chartSlotFilter, setChartSlotFilter] = useState('');
  const [chartRoomName, setChartRoomName] = useState('');

  const studentExams = useMemo(
    () => exams.filter((e) => e.branch === user?.branch),
    [exams, user?.branch]
  );

  const studentAllocations = useMemo(
    () => publishedAssignments.filter((a) => a.rollNumber === user?.rollNumber),
    [publishedAssignments, user?.rollNumber]
  );

  const activeSlip = selectedAssignment || studentAllocations[0] || null;

  // Room chart options for published slots
  const availableRoomNames = useMemo(() => {
    const names = [...new Set(publishedAssignments.map((a) => a.roomName))];
    return names.length > 0 ? names : rooms.map((r) => r.name);
  }, [publishedAssignments, rooms]);

  const effectiveRoomName =
    chartRoomName || activeSlip?.roomName || availableRoomNames[0] || 'Hall A';

  const slotOptions = useMemo(() => {
    const keys = [
      ...new Set(
        publishedAssignments.map((a) => `${a.date} • ${a.time}`)
      ),
    ];
    return keys;
  }, [publishedAssignments]);

  const effectiveSlot =
    chartSlotFilter ||
    (activeSlip ? `${activeSlip.date} • ${activeSlip.time}` : slotOptions[0] || '');

  const currentRoomObj = rooms.find((r) => r.name === effectiveRoomName);
  const currentRoomAssignments = useMemo(
    () =>
      publishedAssignments.filter(
        (a) =>
          a.roomName === effectiveRoomName &&
          (!effectiveSlot || `${a.date} • ${a.time}` === effectiveSlot)
      ),
    [publishedAssignments, effectiveRoomName, effectiveSlot]
  );

  const handleViewSeat = (alloc) => {
    setSelectedAssignment(alloc);
    setChartRoomName(alloc.roomName);
    setChartSlotFilter(`${alloc.date} • ${alloc.time}`);
    setActiveTab('seat-details');
  };

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <StudentLayout
      user={user}
      activeTab={activeTab}
      onSelectTab={setActiveTab}
      searchValue={globalSearch}
      onSearchChange={setGlobalSearch}
      notifications={notifications}
      onClearNotifications={markAllNotificationsRead}
      backendConnected={backendConnected}
      onLogout={handleLogout}
      studentAllocations={studentAllocations}
      rooms={rooms}
    >
      {activeTab === 'overview' && (
        <StudentOverview
          student={user}
          studentExams={studentExams}
          studentAllocations={studentAllocations}
          onViewSeat={handleViewSeat}
          onNavigateTab={setActiveTab}
        />
      )}

      {activeTab === 'schedule' && (
        <ExamSchedule
          studentExams={studentExams}
          studentAllocations={studentAllocations}
          globalSearch={globalSearch}
          onViewSeat={handleViewSeat}
        />
      )}

      {activeTab === 'seat-details' && (
        <SeatDetails
          student={user}
          selectedAssignment={activeSlip}
          studentAllocations={studentAllocations}
          allPublishedAssignments={publishedAssignments}
          rooms={rooms}
          onSelectAssignment={setSelectedAssignment}
        />
      )}

      {activeTab === 'seating-chart' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
          <div className="page-header">
            <div>
              <h1 className="page-title">Room Seating Chart</h1>
              <p className="page-subtitle">
                Read-only view of published examination hall layouts. Your seat is highlighted.
              </p>
            </div>
            <div className="toolbar-group">
              <select
                className="form-select"
                style={{ width: 180 }}
                value={effectiveSlot}
                onChange={(e) => setChartSlotFilter(e.target.value)}
                aria-label="Filter by exam slot"
              >
                {slotOptions.length === 0 ? (
                  <option value="">No published slots</option>
                ) : (
                  slotOptions.map((s) => (
                    <option key={s} value={s}>
                      {s}
                    </option>
                  ))
                )}
              </select>

              <select
                className="form-select"
                style={{ width: 160 }}
                value={effectiveRoomName}
                onChange={(e) => setChartRoomName(e.target.value)}
                aria-label="Select room"
              >
                {availableRoomNames.map((name) => (
                  <option key={name} value={name}>
                    {name}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <SeatingGrid
            room={currentRoomObj}
            assignments={currentRoomAssignments}
            highlightRollNumber={user?.rollNumber}
            title={`${effectiveRoomName} — ${effectiveSlot || 'Seating Layout'}`}
            readOnly
          />
        </div>
      )}
    </StudentLayout>
  );
}
