import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useSmartSeat } from '../context/SmartSeatContext';
import {
  INITIAL_STUDENTS,
  INITIAL_EXAMS,
  INITIAL_ROOMS,
  INITIAL_NOTIFICATIONS,
  buildInitialAllocations,
} from '../data/demoData';
import {
  generateCheckerboardAllocation,
  getRoomAvailableSeatCount,
} from '../utils/allocationUtils';
import { validateSeatingArrangement } from '../utils/validationUtils';
import { allocationService } from '../services/allocationService';
import { roomService } from '../services/roomService';

import TeacherLayout from '../components/teacher/TeacherLayout';
import TeacherOverview from '../components/teacher/TeacherOverview';
import StudentManagement from '../components/teacher/StudentManagement';
import ExamManagement from '../components/teacher/ExamManagement';
import RoomManagement from '../components/teacher/RoomManagement';
import SeatManagement from '../components/teacher/SeatManagement';
import AllocationPage from '../components/teacher/AllocationPage';
import SeatingCharts from '../components/teacher/SeatingCharts';
import ReportsPage from '../components/teacher/ReportsPage';
import SettingsPage from '../components/teacher/SettingsPage';
import RoomCancellationModal from '../components/teacher/RoomCancellationModal';

export default function TeacherDashboard() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const {
    students,
    setStudents,
    exams,
    setExams,
    rooms,
    setRooms,
    allocationsBySlot,
    setAllocationsBySlot,
    notifications,
    addNotification,
    markAllNotificationsRead,
    backendConnected,
    setBackendConnected,
    addToast,
  } = useSmartSeat();

  const [activeTab, setActiveTab] = useState('overview');
  const [globalSearch, setGlobalSearch] = useState('');
  const [seatMgmtRoomId, setSeatMgmtRoomId] = useState('room-a');
  const [cancellationPreview, setCancellationPreview] = useState(null);

  const handleInspectRoomSeats = (roomId) => {
    setSeatMgmtRoomId(roomId);
    setActiveTab('seat-management');
  };

  /**
   * Section 8: Room Cancellation & Reallocation workflow.
   * Marks room unavailable only after previewing moved students & confirming.
   */
  const handleTriggerRoomCancellation = async (cancelledRoom) => {
    const remainingRooms = rooms.filter(
      (r) => r.id !== cancelledRoom.id && r.status !== 'Unavailable'
    );
    const remainingCapacity = remainingRooms.reduce(
      (sum, r) => sum + getRoomAvailableSeatCount(r),
      0
    );

    const affectedSlots = Object.values(allocationsBySlot).filter((slot) =>
      slot.assignments.some((a) => a.roomName === cancelledRoom.name)
    );

    if (affectedSlots.length === 0) {
      // No students seated in this room — mark unavailable immediately
      await roomService.updateRoom(cancelledRoom.id, { status: 'UNAVAILABLE' });
      setRooms((prev) =>
        prev.map((r) =>
          r.id === cancelledRoom.id ? { ...r, status: 'Unavailable' } : r
        )
      );
      addToast(`${cancelledRoom.name} marked Unavailable (0 active seat assignments affected).`, 'info');
      return;
    }

    // Request backend reallocation preview first (fallback to local checkerboard for 2-branch slots)
    const reallocRes = await allocationService.reallocate({
      cancelledRoomId: cancelledRoom.id,
      cancelledRoomName: cancelledRoom.name,
      affectedSlots: affectedSlots.map((s) => s.slotKey),
      confirm: false,
    });
    if (reallocRes.ok && reallocRes.data?.slotPreviews) {
      setCancellationPreview({
        room: cancelledRoom,
        displacedCount: reallocRes.data.displacedCount,
        slotPreviews: reallocRes.data.slotPreviews,
      });
      return;
    }

    let totalDisplaced = 0;
    const slotPreviews = affectedSlots.map((slot) => {
      const displaced = slot.assignments.filter(
        (a) => a.roomName === cancelledRoom.name
      );
      totalDisplaced += displaced.length;

      const slotExams = exams.filter(
        (e) => e.date === slot.date && e.timeSlot === slot.timeSlot
      );

      const studentsByBranch = {};
      const expectedStudents = [];
      slotExams.forEach((ex) => {
        const list = ex.assignedRollNumbers
          ? students.filter((s) => ex.assignedRollNumbers.includes(s.rollNumber))
          : students.filter((s) => s.branch === ex.branch);
        studentsByBranch[ex.branch] = list;
        expectedStudents.push(...list);
      });

      const regen = generateCheckerboardAllocation({
        examsInSlot: slotExams,
        studentsByBranch,
        selectedRooms: remainingRooms,
        slotKey: slot.slotKey,
      });

      const updatedRoomsSnapshot = rooms.map((r) =>
        r.id === cancelledRoom.id ? { ...r, status: 'Unavailable' } : r
      );

      const validation = validateSeatingArrangement({
        assignments: regen.assignments,
        rooms: updatedRoomsSnapshot,
        expectedStudents,
      });

      const newMap = new Map(regen.assignments.map((a) => [a.rollNumber, a]));
      const changedSeats = displaced.map((oldA) => {
        const next = newMap.get(oldA.rollNumber);
        return {
          rollNumber: oldA.rollNumber,
          studentName: oldA.studentName,
          branch: oldA.branch,
          oldRoom: oldA.roomName,
          oldSeat: oldA.seatId,
          newRoom: next?.roomName || null,
          newSeat: next?.seatId || null,
        };
      });

      return {
        slotKey: slot.slotKey,
        date: slot.date,
        timeSlot: slot.timeSlot,
        totalStudents: expectedStudents.length,
        remainingCapacity,
        sufficientCapacity:
          remainingCapacity >= expectedStudents.length &&
          regen.unallocatedStudents.length === 0,
        unallocatedCount: regen.unallocatedStudents.length,
        newAssignments: regen.assignments,
        unallocatedStudents: regen.unallocatedStudents,
        strategy: regen.strategy,
        selectedRoomIds: remainingRooms.map((r) => r.id),
        validation,
        changedSeats,
      };
    });

    setCancellationPreview({
      room: cancelledRoom,
      displacedCount: totalDisplaced,
      slotPreviews,
    });
  };

  const handleConfirmRoomCancellation = async () => {
    if (!cancellationPreview) return;
    const { room, slotPreviews } = cancellationPreview;

    await allocationService.reallocate({
      cancelledRoomId: room.id,
      cancelledRoomName: room.name,
      affectedSlots: slotPreviews.map((sp) => sp.slotKey),
      confirm: true,
    });

    setRooms((prev) =>
      prev.map((r) => (r.id === room.id ? { ...r, status: 'Unavailable' } : r))
    );

    setAllocationsBySlot((prev) => {
      const next = { ...prev };
      slotPreviews.forEach((sp) => {
        next[sp.slotKey] = {
          ...next[sp.slotKey],
          status: 'Draft',
          strategy: sp.strategy || next[sp.slotKey].strategy,
          selectedRoomIds: sp.selectedRoomIds,
          assignments: sp.newAssignments,
          unallocatedStudents: sp.unallocatedStudents,
        };
      });
      return next;
    });

    addNotification(
      `Room Cancelled: ${room.name}`,
      `Students reallocated to remaining rooms in Draft status. Review & publish when ready.`
    );
    addToast(
      `${room.name} marked Unavailable and reallocation saved as Draft (not auto-published).`,
      'warning'
    );
    setCancellationPreview(null);
  };

  const handleResetDemoData = () => {
    setStudents(INITIAL_STUDENTS);
    setExams(INITIAL_EXAMS);
    setRooms(INITIAL_ROOMS);
    setAllocationsBySlot(buildInitialAllocations());
    addToast('Demo dataset restored to initial state.', 'success');
  };

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <TeacherLayout
      user={user}
      activeTab={activeTab}
      onSelectTab={setActiveTab}
      searchValue={globalSearch}
      onSearchChange={setGlobalSearch}
      notifications={notifications}
      onClearNotifications={markAllNotificationsRead}
      backendConnected={backendConnected}
      onLogout={handleLogout}
    >
      {activeTab === 'overview' && (
        <TeacherOverview
          students={students}
          rooms={rooms}
          exams={exams}
          allocationsBySlot={allocationsBySlot}
          onNavigateTab={setActiveTab}
        />
      )}

      {activeTab === 'students' && (
        <StudentManagement
          students={students}
          setStudents={setStudents}
          globalSearch={globalSearch}
          addToast={addToast}
        />
      )}

      {activeTab === 'exams' && (
        <ExamManagement
          exams={exams}
          setExams={setExams}
          students={students}
          addToast={addToast}
        />
      )}

      {activeTab === 'rooms' && (
        <RoomManagement
          rooms={rooms}
          setRooms={setRooms}
          onInspectRoomSeats={handleInspectRoomSeats}
          onTriggerRoomCancellation={handleTriggerRoomCancellation}
          addToast={addToast}
        />
      )}

      {activeTab === 'seat-management' && (
        <SeatManagement
          rooms={rooms}
          setRooms={setRooms}
          allocationsBySlot={allocationsBySlot}
          selectedRoomId={seatMgmtRoomId}
          onSelectRoomId={setSeatMgmtRoomId}
          addToast={addToast}
        />
      )}

      {activeTab === 'allocation' && (
        <AllocationPage
          exams={exams}
          setExams={setExams}
          students={students}
          rooms={rooms}
          allocationsBySlot={allocationsBySlot}
          setAllocationsBySlot={setAllocationsBySlot}
          onTriggerRoomCancellation={handleTriggerRoomCancellation}
          onNavigateCharts={() => setActiveTab('seating-charts')}
          addNotification={addNotification}
          addToast={addToast}
        />
      )}

      {activeTab === 'seating-charts' && (
        <SeatingCharts
          exams={exams}
          students={students}
          rooms={rooms}
          allocationsBySlot={allocationsBySlot}
          setAllocationsBySlot={setAllocationsBySlot}
          setExams={setExams}
          addNotification={addNotification}
          addToast={addToast}
        />
      )}

      {activeTab === 'reports' && (
        <ReportsPage
          exams={exams}
          rooms={rooms}
          allocationsBySlot={allocationsBySlot}
        />
      )}

      {activeTab === 'settings' && (
        <SettingsPage
          backendConnected={backendConnected}
          setBackendConnected={setBackendConnected}
          onResetDemoData={handleResetDemoData}
          addToast={addToast}
        />
      )}

      <RoomCancellationModal
        preview={cancellationPreview}
        onClose={() => setCancellationPreview(null)}
        onConfirm={handleConfirmRoomCancellation}
      />
    </TeacherLayout>
  );
}
