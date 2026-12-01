import React from 'react';

const TONE_MAP = {
  primary: { bg: '#e8eef9', color: '#0f2557' },
  indigo: { bg: '#eef2ff', color: '#4338ca' },
  success: { bg: '#dcfce7', color: '#15803d' },
  warning: { bg: '#fef3c7', color: '#b45309' },
  error: { bg: '#fee2e2', color: '#b91c1c' },
  neutral: { bg: '#f1f5f9', color: '#475569' },
};

export default function StatCard({ label, value, hint, icon: Icon, tone = 'primary' }) {
  const palette = TONE_MAP[tone] || TONE_MAP.primary;

  return (
    <div className="stat-card">
      <div>
        <div className="stat-label">{label}</div>
        <div className="stat-value">{value}</div>
        {hint && <div className="stat-hint">{hint}</div>}
      </div>
      {Icon && (
        <div
          className="stat-icon"
          style={{ backgroundColor: palette.bg, color: palette.color }}
        >
          <Icon size={20} />
        </div>
      )}
    </div>
  );
}
