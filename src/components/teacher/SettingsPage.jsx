import React, { useState } from 'react';
import { RefreshCw, Server, CheckCircle2, WifiOff } from 'lucide-react';
import { API_BASE_URL } from '../../services/api';
import { roomService } from '../../services/roomService';

export default function SettingsPage({
  backendConnected,
  setBackendConnected,
  onResetDemoData,
  addToast,
}) {
  const [testing, setTesting] = useState(false);

  const handleTestConnection = async () => {
    setTesting(true);
    const res = await roomService.getRooms();
    setBackendConnected(res.ok);
    addToast(
      res.ok
        ? 'Connected to SmartSeat Backend API!'
        : `Backend unreachable at ${API_BASE_URL}. Running in Demo Mode.`,
      res.ok ? 'success' : 'warning'
    );
    setTesting(false);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Portal Settings &amp; API Configuration</h1>
          <p className="page-subtitle">
            Manage FastAPI / Spring Boot backend connectivity and hackathon demo state.
          </p>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h3 className="card-title">Backend API Integration</h3>
        </div>
        <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <Server size={18} color="var(--color-primary)" />
            <span>
              Configured Endpoint: <code>{API_BASE_URL}</code>
            </span>
          </div>

          <div className={`alert ${backendConnected ? 'alert-success' : 'alert-warning'}`}>
            {backendConnected ? <CheckCircle2 size={18} /> : <WifiOff size={18} />}
            <span>
              {backendConnected
                ? 'Backend API is live and responding.'
                : 'Backend API is currently unavailable. SmartSeat is operating safely in local Demo Mode.'}
            </span>
          </div>

          <div>
            <button
              type="button"
              className="btn btn-primary"
              onClick={handleTestConnection}
              disabled={testing}
            >
              <RefreshCw size={15} />
              {testing ? 'Checking API...' : 'Test Backend Connection'}
            </button>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h3 className="card-title">Demo Workspace Controls</h3>
        </div>
        <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <p style={{ fontSize: 13.5, color: 'var(--color-text-secondary)' }}>
            Reset all students (760), rooms (8 / 628 seats), exam schedules, and published
            seating charts back to the default demonstration dataset.
          </p>
          <div>
            <button type="button" className="btn btn-outline" onClick={onResetDemoData}>
              <RefreshCw size={15} />
              Reset Demo Dataset
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
