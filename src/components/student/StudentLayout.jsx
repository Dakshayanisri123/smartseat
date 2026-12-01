import React, { useState } from 'react';
import {
  LayoutDashboard,
  CalendarDays,
  Ticket,
  Grid3X3,
} from 'lucide-react';
import Sidebar from '../common/Sidebar';
import Navbar from '../common/Navbar';
import StudentChatbot from './StudentChatbot';

const STUDENT_NAV = [
  { key: 'overview', label: 'Overview', icon: LayoutDashboard },
  { key: 'schedule', label: 'Exam Schedule', icon: CalendarDays },
  { key: 'seat-details', label: 'Seat Details', icon: Ticket },
  { key: 'seating-chart', label: 'Room Seating Chart', icon: Grid3X3 },
];

export default function StudentLayout({
  user,
  activeTab,
  onSelectTab,
  searchValue,
  onSearchChange,
  notifications,
  onClearNotifications,
  backendConnected,
  onLogout,
  studentAllocations,
  rooms,
  children,
}) {
  const [sidebarOpen, setSidebarOpen] = useState(false);

  return (
    <div className="app-shell">
      <Sidebar
        navItems={STUDENT_NAV}
        activeKey={activeTab}
        onSelect={onSelectTab}
        roleLabel="Student Portal"
        isOpen={sidebarOpen}
        onClose={() => setSidebarOpen(false)}
      />

      <div className="main-area">
        <Navbar
          user={user}
          searchValue={searchValue}
          onSearchChange={onSearchChange}
          searchPlaceholder="Search subject, room, or seat..."
          notifications={notifications}
          onClearNotifications={onClearNotifications}
          backendConnected={backendConnected}
          onToggleSidebar={() => setSidebarOpen(true)}
          onLogout={onLogout}
        />

        <main className="page-content">{children}</main>
      </div>

      <StudentChatbot
        student={user}
        publishedAllocations={studentAllocations}
        rooms={rooms}
      />
    </div>
  );
}
