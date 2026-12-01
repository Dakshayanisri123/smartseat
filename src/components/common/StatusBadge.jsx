import React from 'react';

const STATUS_CLASS = {
  Published: 'badge-success',
  Available: 'badge-success',
  Allocated: 'badge-indigo',
  Scheduled: 'badge-info',
  Validated: 'badge-success',
  Draft: 'badge-warning',
  Pending: 'badge-warning',
  Unavailable: 'badge-error',
  Broken: 'badge-error',
  Blocked: 'badge-neutral',
  Sufficient: 'badge-success',
  Insufficient: 'badge-error',
  CSE: 'badge-branch-cse',
  ECE: 'badge-branch-ece',
  ME: 'badge-branch-me',
  Civil: 'badge-branch-civil',
};

export default function StatusBadge({ status, label }) {
  const cls = STATUS_CLASS[status] || 'badge-neutral';
  return <span className={`badge ${cls}`}>{label || status}</span>;
}
