import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import {
  INITIAL_STUDENTS,
  INITIAL_EXAMS,
  INITIAL_ROOMS,
  INITIAL_NOTIFICATIONS,
  buildInitialAllocations,
} from '../data/demoData';
import { studentService } from '../services/studentService';
import { examService } from '../services/examService';
import { roomService } from '../services/roomService';
import { allocationService } from '../services/allocationService';
import { useAuth } from './AuthContext';

const SmartSeatContext = createContext(null);

export function SmartSeatProvider({ children }) {
  const { user } = useAuth();
  const [students, setStudents] = useState(INITIAL_STUDENTS);
  const [exams, setExams] = useState(INITIAL_EXAMS);
  const [rooms, setRooms] = useState(INITIAL_ROOMS);
  const [allocationsBySlot, setAllocationsBySlot] = useState(() =>
    buildInitialAllocations()
  );
  const [notifications, setNotifications] = useState(INITIAL_NOTIFICATIONS);
  const [backendConnected, setBackendConnected] = useState(false);
  const [toasts, setToasts] = useState([]);

  const addToast = useCallback((message, type = 'info') => {
    const id = `toast-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`;
    setToasts((prev) => [...prev, { id, message, type }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 4500);
  }, []);

  const addNotification = useCallback((title, message) => {
    setNotifications((prev) => [
      {
        id: `notif-${Date.now()}`,
        title,
        message,
        time: 'Just now',
        read: false,
      },
      ...prev,
    ]);
  }, []);

  const markAllNotificationsRead = useCallback(() => {
    setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
  }, []);

  // Sync from backend when authenticated (without crashing if offline)
  useEffect(() => {
    let active = true;
    async function syncFromBackend() {
      const token = localStorage.getItem('smartseat_token');
      if (!user || !token || token.startsWith('demo-jwt-')) {
        if (active) setBackendConnected(false);
        return;
      }

      const isTeacher = user.role === 'teacher';
      const [stuRes, examRes, roomRes, allocRes] = await Promise.all([
        isTeacher ? studentService.getStudents() : Promise.resolve({ ok: false }),
        examService.getExams(),
        roomService.getRooms(),
        allocationService.getAllocations(),
      ]);

      if (!active) return;

      const anyLive = stuRes.ok || examRes.ok || roomRes.ok || allocRes.ok;
      setBackendConnected(anyLive);

      if (stuRes.ok && Array.isArray(stuRes.data)) setStudents(stuRes.data);
      if (examRes.ok && Array.isArray(examRes.data)) setExams(examRes.data);
      if (roomRes.ok && Array.isArray(roomRes.data)) setRooms(roomRes.data);
      if (allocRes.ok && allocRes.data && typeof allocRes.data === 'object') {
        setAllocationsBySlot(allocRes.data);
      }
    }
    syncFromBackend();
    return () => {
      active = false;
    };
  }, [user]);

  // Flatten published assignments for student queries & overview
  const publishedAssignments = Object.values(allocationsBySlot)
    .filter((slot) => slot.status === 'Published')
    .flatMap((slot) =>
      slot.assignments.map((a) => ({ ...a, status: 'Published' }))
    );

  return (
    <SmartSeatContext.Provider
      value={{
        students,
        setStudents,
        exams,
        setExams,
        rooms,
        setRooms,
        allocationsBySlot,
        setAllocationsBySlot,
        publishedAssignments,
        notifications,
        addNotification,
        markAllNotificationsRead,
        backendConnected,
        setBackendConnected,
        addToast,
      }}
    >
      {children}
      {toasts.length > 0 && (
        <div className="toast-container no-print" aria-live="polite">
          {toasts.map((toast) => (
            <div key={toast.id} className={`toast toast-${toast.type}`}>
              <span>{toast.message}</span>
            </div>
          ))}
        </div>
      )}
    </SmartSeatContext.Provider>
  );
}

export function useSmartSeat() {
  const ctx = useContext(SmartSeatContext);
  if (!ctx) throw new Error('useSmartSeat must be used inside SmartSeatProvider');
  return ctx;
}
