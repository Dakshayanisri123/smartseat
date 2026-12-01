import React from 'react';
import { GraduationCap, X } from 'lucide-react';

export default function Sidebar({
  navItems,
  activeKey,
  onSelect,
  roleLabel,
  isOpen,
  onClose,
}) {
  return (
    <>
      <div
        className={`sidebar-overlay ${isOpen ? 'open' : ''}`}
        onClick={onClose}
        aria-hidden="true"
      />
      <aside className={`sidebar ${isOpen ? 'open' : ''}`}>
        <div className="sidebar-header">
          <div className="brand-logo-row">
            <div className="brand-icon-box">
              <GraduationCap size={22} />
            </div>
            <div>
              <div className="brand-title" style={{ fontSize: 17 }}>
                SmartSeat
              </div>
              <div className="brand-tag">{roleLabel}</div>
            </div>
          </div>
          <button
            type="button"
            className="mobile-menu-btn"
            style={{ color: '#fff', borderColor: 'rgba(255,255,255,0.25)' }}
            onClick={onClose}
            aria-label="Close navigation menu"
          >
            <X size={18} />
          </button>
        </div>

        <nav className="sidebar-nav" aria-label="Dashboard navigation">
          <div className="sidebar-section-label">Workspace</div>
          {navItems.map((item) => {
            const Icon = item.icon;
            const isActive = activeKey === item.key;
            return (
              <button
                key={item.key}
                type="button"
                className={`sidebar-link ${isActive ? 'active' : ''}`}
                onClick={() => {
                  onSelect(item.key);
                  onClose();
                }}
              >
                <Icon size={18} />
                <span>{item.label}</span>
              </button>
            );
          })}
        </nav>

        <div className="sidebar-footer">
          <div>SmartSeat Exam Portal</div>
          <div style={{ marginTop: 2, color: '#64748b' }}>Academic Session 2026–27</div>
        </div>
      </aside>
    </>
  );
}
