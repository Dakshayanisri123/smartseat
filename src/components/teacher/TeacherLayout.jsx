import React, { useState } from 'react';
import {
  LayoutDashboard,
  Users,
  CalendarClock,
  Building2,
  Armchair,
  Cpu,
  Grid3X3,
  FileBarChart2,
  Settings,
} from 'lucide-react';
import Sidebar from '../common/Sidebar';
import Navbar from '../common/Navbar';

const TEACHER_NAV = [
  { key: 'overview', label: 'Overview', icon: LayoutDashboard },
  { key: 'students', label: 'Students', icon: Users },
  { key: 'exams', label: 'Exams', icon: CalendarClock },
  { key: 'rooms', label: 'Rooms', icon: Building2 },
  { key: 'seat-management', label: 'Seat Management', icon: Armchair },
  { key: 'allocation', label: 'Seat Allocation', icon: Cpu },
  { key: 'seating-charts', label: 'Seating Charts', icon: Grid3X3 },
  { key: 'reports', label: 'Reports', icon: FileBarChart2 },
  { key: 'settings', label: 'Settings', icon: Settings },
];

export default function TeacherLayout({
  user,
  activeTab,
  onSelectTab,
  searchValue,
  onSearchChange,
  notifications,
  onClearNotifications,
  backendConnected,
  onLogout,
  children,
}) {
  const [sidebarOpen, setSidebarOpen] = useState(false);

  return (
    <div className="app-shell">
      <Sidebar
        navItems={TEACHER_NAV}
        activeKey={activeTab}
        onSelect={onSelectTab}
        roleLabel="Exam Cell Admin"
        isOpen={sidebarOpen}
        onClose={() => setSidebarOpen(false)}
      />

      <div className="main-area">
        <Navbar
          user={user}
          searchValue={searchValue}
          onSearchChange={onSearchChange}
          searchPlaceholder="Search roll number, subject, or room..."
          notifications={notifications}
          onClearNotifications={onClearNotifications}
          backendConnected={backendConnected}
          onToggleSidebar={() => setSidebarOpen(true)}
          onLogout={onLogout}
        />

        <main className="page-content">{children}</main>
      </div>
    </div>
  );
}
