import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, FileQuestion } from 'lucide-react';

export default function NotFound() {
  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: 24,
      }}
    >
      <div className="card" style={{ maxWidth: 420, width: '100%', textAlign: 'center', padding: 32 }}>
        <div
          style={{
            width: 52,
            height: 52,
            margin: '0 auto 16px',
            borderRadius: '50%',
            backgroundColor: 'var(--color-primary-light)',
            color: 'var(--color-primary)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
          }}
        >
          <FileQuestion size={26} />
        </div>
        <h1 style={{ fontSize: 22, fontWeight: 700 }}>Page Not Found</h1>
        <p style={{ color: 'var(--color-text-secondary)', marginTop: 8, marginBottom: 20 }}>
          The page you requested does not exist on the SmartSeat portal.
        </p>
        <Link to="/" className="btn btn-primary">
          <ArrowLeft size={16} />
          Back to Portal
        </Link>
      </div>
    </div>
  );
}
