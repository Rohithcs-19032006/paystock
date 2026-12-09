import React, { useState, useEffect } from 'react';
import { setOnUnauthorized } from './api';
import { Auth } from './Auth';
import { CustomerView } from './CustomerView';
import { AdminView } from './AdminView';
import './style.css';

export const App: React.FC = () => {
  const [token, setToken] = useState<string | null>(null);
  const [role, setRole] = useState<string | null>(null);
  const [subject, setSubject] = useState<string | null>(null);
  const [viewMode, setViewMode] = useState<'customer' | 'admin'>('customer');

  useEffect(() => {
    setOnUnauthorized(() => {
      // Clear token in memory on 401
      setToken(null);
      setRole(null);
      setSubject(null);
    });
  }, []);

  const handleLogin = (jwt: string, userRole: string, userSubject: string) => {
    setToken(jwt);
    setRole(userRole);
    setSubject(userSubject);
    setViewMode(userRole === 'ADMIN' ? 'admin' : 'customer');
  };

  const handleLogout = () => {
    setToken(null);
    setRole(null);
    setSubject(null);
  };

  if (!token) {
    return <Auth onLogin={handleLogin} />;
  }

  return (
    <div>
      <header>
        <div className="header-title">
          <span>📦 PayStock Saga Orchestrator</span>
        </div>
        <div className="user-badge">
          <span>
            User: <strong>{subject}</strong>
          </span>
          <span className={`role-tag ${role === 'ADMIN' ? 'admin' : ''}`}>{role}</span>

          {role === 'ADMIN' && (
            <button
              className="btn-secondary btn-sm"
              onClick={() => setViewMode(viewMode === 'admin' ? 'customer' : 'admin')}
            >
              Switch to {viewMode === 'admin' ? 'Customer View' : 'Admin View'}
            </button>
          )}

          <button className="btn-secondary btn-sm" onClick={handleLogout}>
            Sign Out
          </button>
        </div>
      </header>

      <div className="container">
        {viewMode === 'admin' && role === 'ADMIN' ? (
          <AdminView token={token} />
        ) : (
          <CustomerView token={token} customerId={subject || 'test-user'} />
        )}
      </div>
    </div>
  );
};

export default App;
