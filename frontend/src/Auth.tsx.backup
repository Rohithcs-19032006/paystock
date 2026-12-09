import React, { useState, useEffect } from 'react';
import { api, parseJwtPayload } from './api';

interface AuthProps {
  onLogin: (token: string, role: string, subject: string) => void;
}

export const Auth: React.FC<AuthProps> = ({ onLogin }) => {
  const [hasDevToken, setHasDevToken] = useState<boolean | null>(null);
  const [manualToken, setManualToken] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    let mounted = true;
    api.checkDevTokenEndpoint().then((available) => {
      if (mounted) {
        setHasDevToken(available);
      }
    });
    return () => {
      mounted = false;
    };
  }, []);

  const handleDevSignIn = async (role: 'CUSTOMER' | 'ADMIN') => {
    setError(null);
    setLoading(true);
    try {
      const res = await api.getDevToken(role);
      onLogin(res.token, res.role, res.subject);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to fetch dev token');
    } finally {
      setLoading(false);
    }
  };

  const handleManualSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (!manualToken.trim()) {
      setError('Please enter a valid JWT token');
      return;
    }

    const payload = parseJwtPayload(manualToken.trim());
    if (!payload) {
      setError('Invalid JWT structure');
      return;
    }

    const roles = payload.roles || [];
    const role = roles.includes('ADMIN') ? 'ADMIN' : 'CUSTOMER';
    const subject = payload.sub || 'user';
    onLogin(manualToken.trim(), role, subject);
  };

  if (hasDevToken === null) {
    return (
      <div className="card" style={{ maxWidth: 450, margin: '60px auto' }}>
        <p>Checking environment...</p>
      </div>
    );
  }

  return (
    <div className="card" style={{ maxWidth: 480, margin: '60px auto' }}>
      <h2 className="card-title" style={{ fontSize: '1.4rem', justifyContent: 'center' }}>
        PayStock Sign In
      </h2>

      {error && <div className="alert alert-error">{error}</div>}

      {hasDevToken ? (
        <div>
          <p style={{ marginBottom: 16, color: 'var(--text-muted)', textAlign: 'center' }}>
            Development mode active. Fast sign-in available:
          </p>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <button
              className="btn-primary"
              disabled={loading}
              onClick={() => handleDevSignIn('CUSTOMER')}
            >
              Sign in as CUSTOMER (test-user)
            </button>
            <button
              className="btn-secondary"
              disabled={loading}
              onClick={() => handleDevSignIn('ADMIN')}
            >
              Sign in as ADMIN (test-user)
            </button>
          </div>
          <div style={{ marginTop: 24, borderTop: '1px solid var(--border)', paddingTop: 16 }}>
            <details>
              <summary style={{ cursor: 'pointer', fontSize: '0.85rem', color: 'var(--text-muted)' }}>
                Or paste a custom JWT
              </summary>
              <form onSubmit={handleManualSubmit} style={{ marginTop: 12 }}>
                <div className="form-group">
                  <textarea
                    rows={3}
                    placeholder="Paste JWT here..."
                    value={manualToken}
                    onChange={(e) => setManualToken(e.target.value)}
                  />
                </div>
                <button type="submit" className="btn-secondary" style={{ width: '100%' }}>
                  Authenticate with JWT
                </button>
              </form>
            </details>
          </div>
        </div>
      ) : (
        <form onSubmit={handleManualSubmit}>
          <p style={{ marginBottom: 16, color: 'var(--text-muted)' }}>
            Production profile detected. Enter your JWT token to authenticate:
          </p>
          <div className="form-group">
            <label>JWT Bearer Token</label>
            <textarea
              rows={4}
              placeholder="eyJhbGciOi..."
              value={manualToken}
              onChange={(e) => setManualToken(e.target.value)}
            />
          </div>
          <button type="submit" className="btn-primary" style={{ width: '100%' }}>
            Sign In
          </button>
        </form>
      )}
    </div>
  );
};
