import React, { useState, useRef, useEffect } from 'react';
import {
  Bell,
  Search,
  Menu,
  LogOut,
  User,
  ChevronDown,
  WifiOff,
  CheckCircle2,
} from 'lucide-react';

export default function Navbar({
  user,
  searchValue,
  onSearchChange,
  searchPlaceholder = 'Search exams, rooms, or roll numbers...',
  notifications = [],
  onClearNotifications,
  onToggleSidebar,
  onLogout,
  backendConnected,
}) {
  const [notifOpen, setNotifOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const notifRef = useRef(null);
  const profileRef = useRef(null);

  useEffect(() => {
    const handleClickOutside = (event) => {
      if (notifRef.current && !notifRef.current.contains(event.target)) {
        setNotifOpen(false);
      }
      if (profileRef.current && !profileRef.current.contains(event.target)) {
        setProfileOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const initials = (user?.name || 'U')
    .split(' ')
    .map((part) => part[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();

  const unreadCount = notifications.filter((n) => !n.read).length;

  return (
    <header className="topbar no-print">
      <div className="topbar-left">
        <button
          type="button"
          className="mobile-menu-btn"
          onClick={onToggleSidebar}
          aria-label="Open navigation menu"
        >
          <Menu size={20} />
        </button>

        <div className="topbar-search">
          <Search size={15} className="topbar-search-icon" />
          <input
            type="text"
            value={searchValue}
            onChange={(e) => onSearchChange?.(e.target.value)}
            placeholder={searchPlaceholder}
            aria-label="Global search"
          />
        </div>
      </div>

      <div className="topbar-right">
        <span
          className={`badge ${backendConnected ? 'badge-success' : 'badge-warning'}`}
          title={
            backendConnected
              ? 'Connected to SmartSeat Backend API'
              : 'Backend unavailable — running in local Demo Mode'
          }
        >
          {backendConnected ? <CheckCircle2 size={12} /> : <WifiOff size={12} />}
          {backendConnected ? 'API Live' : 'Demo Mode'}
        </span>

        <div className="dropdown-wrapper" ref={notifRef}>
          <button
            type="button"
            className="icon-btn"
            onClick={() => setNotifOpen((prev) => !prev)}
            aria-label="Notifications"
          >
            <Bell size={18} />
            {unreadCount > 0 && <span className="notif-dot" />}
          </button>

          {notifOpen && (
            <div className="dropdown-menu">
              <div className="dropdown-header">
                <span>Notifications ({notifications.length})</span>
                {notifications.length > 0 && (
                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    style={{ padding: '2px 6px', fontSize: 11.5 }}
                    onClick={() => onClearNotifications?.()}
                  >
                    Mark all read
                  </button>
                )}
              </div>
              {notifications.length === 0 ? (
                <div className="notif-item" style={{ color: 'var(--color-text-muted)' }}>
                  No new notifications.
                </div>
              ) : (
                <div style={{ maxHeight: 280, overflowY: 'auto' }}>
                  {notifications.map((item) => (
                    <div
                      key={item.id}
                      className="notif-item"
                      style={{
                        backgroundColor: item.read ? 'transparent' : '#f8fafc',
                      }}
                    >
                      <div style={{ fontWeight: item.read ? 500 : 600 }}>{item.title}</div>
                      <div style={{ color: 'var(--color-text-secondary)', marginTop: 2 }}>
                        {item.message}
                      </div>
                      <div style={{ color: 'var(--color-text-muted)', fontSize: 11, marginTop: 4 }}>
                        {item.time}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>

        <div className="dropdown-wrapper" ref={profileRef}>
          <button
            type="button"
            className="profile-pill"
            onClick={() => setProfileOpen((prev) => !prev)}
          >
            <div className="avatar-circle">{initials}</div>
            <div className="profile-meta">
              <div className="profile-name">{user?.name}</div>
              <div className="profile-role">
                {user?.role === 'teacher' ? 'Exam Cell Admin' : `${user?.branch} • Year ${user?.year}`}
              </div>
            </div>
            <ChevronDown size={15} color="#64748b" />
          </button>

          {profileOpen && (
            <div className="dropdown-menu profile-menu">
              <div className="dropdown-header" style={{ flexDirection: 'column', alignItems: 'flex-start', gap: 2 }}>
                <span>{user?.name}</span>
                <span style={{ fontSize: 11.5, fontWeight: 400, color: 'var(--color-text-muted)' }}>
                  {user?.email || user?.rollNumber}
                </span>
              </div>
              <div className="dropdown-item" style={{ cursor: 'default', color: 'var(--color-text-secondary)' }}>
                <User size={15} />
                <span>Role: {user?.role === 'teacher' ? 'Teacher / Exam Cell' : 'Student'}</span>
              </div>
              <button
                type="button"
                className="dropdown-item"
                style={{ color: 'var(--color-error)' }}
                onClick={onLogout}
              >
                <LogOut size={15} />
                <span>Sign Out</span>
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
