import React, { createContext, useContext, useState, useEffect } from 'react';
import { authService } from '../services/authService';
import { INITIAL_STUDENTS } from '../data/demoData';

const AuthContext = createContext(null);

const STORAGE_KEY = 'smartseat_user';

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEY);
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [authError, setAuthError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (user) {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(user));
    } else {
      localStorage.removeItem(STORAGE_KEY);
      localStorage.removeItem('smartseat_token');
    }
  }, [user]);

  const login = async ({ identifier, password, role }) => {
    setAuthError('');
    setLoading(true);
    const trimmedId = String(identifier || '').trim();

    // 1. Try real backend JWT auth endpoint (POST /api/auth/login)
    const apiRes = await authService.login({
      identifier: trimmedId,
      password,
      role,
    });

    if (apiRes.ok && apiRes.data?.user) {
      if (apiRes.data.token) {
        localStorage.setItem('smartseat_token', apiRes.data.token);
      }
      setUser(apiRes.data.user);
      setLoading(false);
      return { ok: true, user: apiRes.data.user, fromBackend: true };
    }

    // 2. Demo authentication fallback when backend is unavailable
    if (!apiRes.isNetworkError && apiRes.error) {
      setAuthError(apiRes.error);
      setLoading(false);
      return { ok: false, error: apiRes.error };
    }

    if (role === 'student') {
      const foundStudent = INITIAL_STUDENTS.find(
        (s) => s.rollNumber === trimmedId
      );
      if (
        (trimmedId === '2400080261' && password === 'student123') ||
        (foundStudent && password === 'student123')
      ) {
        const studentObj = foundStudent || {
          rollNumber: '2400080261',
          name: 'Dakshayani Sri',
          branch: 'CSE',
          year: 3,
        };
        const loggedUser = {
          role: 'student',
          rollNumber: studentObj.rollNumber,
          name: studentObj.name,
          branch: studentObj.branch,
          year: studentObj.year,
        };
        localStorage.setItem('smartseat_token', 'demo-jwt-student-token');
        setUser(loggedUser);
        setLoading(false);
        return { ok: true, user: loggedUser, fromBackend: false };
      }
      const msg = 'Invalid student roll number or password. Try 2400080261 / student123.';
      setAuthError(msg);
      setLoading(false);
      return { ok: false, error: msg };
    }

    if (role === 'teacher') {
      if (
        trimmedId.toLowerCase() === 'examcell@college.edu' &&
        password === 'teacher123'
      ) {
        const loggedUser = {
          role: 'teacher',
          email: 'examcell@college.edu',
          name: 'Dr. Kavita Rao',
          department: 'Controller of Examinations',
        };
        localStorage.setItem('smartseat_token', 'demo-jwt-teacher-token');
        setUser(loggedUser);
        setLoading(false);
        return { ok: true, user: loggedUser, fromBackend: false };
      }
      const msg = 'Invalid teacher email or password. Try examcell@college.edu / teacher123.';
      setAuthError(msg);
      setLoading(false);
      return { ok: false, error: msg };
    }

    setLoading(false);
    return { ok: false, error: 'Unsupported role.' };
  };

  const logout = () => {
    setUser(null);
    setAuthError('');
  };

  return (
    <AuthContext.Provider value={{ user, login, logout, authError, setAuthError, loading }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
