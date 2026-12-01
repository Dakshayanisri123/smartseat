import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  GraduationCap,
  ShieldCheck,
  UserCheck,
  Sparkles,
  CheckCircle2,
  AlertCircle,
  Lock,
  Mail,
  Hash,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function Login() {
  const { login, authError, setAuthError, loading } = useAuth();
  const navigate = useNavigate();

  const [role, setRole] = useState('student');
  const [identifier, setIdentifier] = useState('2400080261');
  const [password, setPassword] = useState('student123');

  const handleRoleSwitch = (nextRole) => {
    setRole(nextRole);
    setAuthError('');
    if (nextRole === 'student') {
      setIdentifier('2400080261');
      setPassword('student123');
    } else {
      setIdentifier('examcell@college.edu');
      setPassword('teacher123');
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const res = await login({ identifier, password, role });
    if (res.ok) {
      navigate(res.user.role === 'teacher' ? '/teacher' : '/student');
    }
  };

  const handleQuickDemo = async (demoRole) => {
    const creds =
      demoRole === 'student'
        ? { identifier: '2400080261', password: 'student123', role: 'student' }
        : { identifier: 'examcell@college.edu', password: 'teacher123', role: 'teacher' };
    setRole(demoRole);
    setIdentifier(creds.identifier);
    setPassword(creds.password);
    const res = await login(creds);
    if (res.ok) {
      navigate(demoRole === 'teacher' ? '/teacher' : '/student');
    }
  };

  return (
    <div className="login-page">
      <section className="login-brand-panel">
        <div className="brand-logo-row">
          <div className="brand-icon-box">
            <GraduationCap size={24} />
          </div>
          <div>
            <div className="brand-title">SmartSeat</div>
            <div className="brand-tag">University Examination Seat Allocation Platform</div>
          </div>
        </div>

        <div className="login-hero">
          <h1>Automated, Conflict-Free Exam Seating in Seconds</h1>
          <p>
            Built for examination cells and students to manage room capacity, enforce
            anti-malpractice checkerboard seating, handle last-minute room cancellations,
            and publish verified seating charts.
          </p>

          <div className="login-feature-list">
            <div className="login-feature-item">
              <CheckCircle2 size={18} color="#93c5fd" />
              <span>Checkerboard &amp; constraint-validated seat allocation across 8 halls</span>
            </div>
            <div className="login-feature-item">
              <ShieldCheck size={18} color="#93c5fd" />
              <span>Zero same-branch horizontal or vertical adjacency violations</span>
            </div>
            <div className="login-feature-item">
              <Sparkles size={18} color="#93c5fd" />
              <span>SmartSeat AI Assistant for instant student seat &amp; hall lookup</span>
            </div>
          </div>
        </div>

        <div style={{ fontSize: 12, color: '#94a3b8' }}>
          SmartSeat • Enterprise Examination Management Portal
        </div>
      </section>

      <section className="login-form-panel">
        <div className="login-card">
          <div style={{ marginBottom: 20 }}>
            <h2 style={{ fontSize: 22, fontWeight: 700, color: 'var(--color-primary)' }}>
              Sign in to SmartSeat
            </h2>
            <p style={{ color: 'var(--color-text-secondary)', fontSize: 13.5, marginTop: 4 }}>
              Select your portal role and enter your credentials.
            </p>
          </div>

          <div className="role-toggle" role="tablist" aria-label="Select portal role">
            <button
              type="button"
              role="tab"
              aria-selected={role === 'student'}
              className={`role-toggle-btn ${role === 'student' ? 'active' : ''}`}
              onClick={() => handleRoleSwitch('student')}
            >
              <UserCheck size={16} />
              <span>Student</span>
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={role === 'teacher'}
              className={`role-toggle-btn ${role === 'teacher' ? 'active' : ''}`}
              onClick={() => handleRoleSwitch('teacher')}
            >
              <ShieldCheck size={16} />
              <span>Teacher / Exam Cell</span>
            </button>
          </div>

          {authError && (
            <div className="alert alert-error" style={{ marginBottom: 16 }}>
              <AlertCircle size={17} style={{ flexShrink: 0, marginTop: 2 }} />
              <span>{authError}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div className="form-group">
              <label className="form-label" htmlFor="login-identifier">
                {role === 'student' ? 'University Roll Number' : 'Official Email Address'}
              </label>
              <div style={{ position: 'relative' }}>
                {role === 'student' ? (
                  <Hash
                    size={16}
                    style={{
                      position: 'absolute',
                      left: 11,
                      top: '50%',
                      transform: 'translateY(-50%)',
                      color: 'var(--color-text-muted)',
                    }}
                  />
                ) : (
                  <Mail
                    size={16}
                    style={{
                      position: 'absolute',
                      left: 11,
                      top: '50%',
                      transform: 'translateY(-50%)',
                      color: 'var(--color-text-muted)',
                    }}
                  />
                )}
                <input
                  id="login-identifier"
                  type={role === 'student' ? 'text' : 'email'}
                  className="form-input"
                  style={{ paddingLeft: 34 }}
                  value={identifier}
                  onChange={(e) => setIdentifier(e.target.value)}
                  placeholder={role === 'student' ? 'e.g. 2400080261' : 'examcell@college.edu'}
                  required
                />
              </div>
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="login-password">
                Password
              </label>
              <div style={{ position: 'relative' }}>
                <Lock
                  size={16}
                  style={{
                    position: 'absolute',
                    left: 11,
                    top: '50%',
                    transform: 'translateY(-50%)',
                    color: 'var(--color-text-muted)',
                  }}
                />
                <input
                  id="login-password"
                  type="password"
                  className="form-input"
                  style={{ paddingLeft: 34 }}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Enter your password"
                  required
                />
              </div>
            </div>

            <button
              type="submit"
              className="btn btn-primary btn-lg"
              style={{ width: '100%', marginTop: 4 }}
              disabled={loading}
            >
              {loading
                ? 'Signing in...'
                : role === 'student'
                ? 'Login as Student'
                : 'Login as Teacher / Exam Cell'}
            </button>
          </form>

          <div className="demo-box">
            <div className="demo-box-title">Quick Demo Login</div>
            <div className="demo-actions">
              <button
                type="button"
                className="btn btn-outline btn-sm"
                onClick={() => handleQuickDemo('student')}
              >
                Demo Student
              </button>
              <button
                type="button"
                className="btn btn-outline btn-sm"
                onClick={() => handleQuickDemo('teacher')}
              >
                Demo Teacher
              </button>
            </div>
            <div style={{ marginTop: 10, fontSize: 11.5, color: 'var(--color-text-muted)', lineHeight: 1.5 }}>
              <div>Student: <strong>2400080261</strong> / <code>student123</code></div>
              <div>Teacher: <strong>examcell@college.edu</strong> / <code>teacher123</code></div>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
