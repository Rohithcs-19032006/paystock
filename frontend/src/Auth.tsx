
import React, { useEffect, useState } from 'react';
import { api, parseJwtPayload } from './api';

interface AuthProps {
  onLogin: (token: string, role: string, subject: string) => void;
}

type Role = 'CUSTOMER' | 'ADMIN';

export const Auth: React.FC<AuthProps> = ({ onLogin }) => {
  const [hasDevToken, setHasDevToken] = useState<boolean | null>(null);
  const [selectedRole, setSelectedRole] = useState<Role>('CUSTOMER');
  const [manualToken, setManualToken] = useState('');
  const [jwtOpen, setJwtOpen] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    let mounted = true;

    api.checkDevTokenEndpoint().then((available) => {
      if (mounted) setHasDevToken(available);
    });

    return () => {
      mounted = false;
    };
  }, []);

  const handleDevSignIn = async (role: Role) => {
    setError(null);
    setSelectedRole(role);
    setLoading(true);

    try {
      const response = await api.getDevToken(role);
      onLogin(response.token, response.role, response.subject);
    } catch (err: unknown) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to obtain development token.'
      );
    } finally {
      setLoading(false);
    }
  };

  const handleManualSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    setError(null);

    const token = manualToken.trim();

    if (!token) {
      setError('Please enter a JWT bearer token.');
      return;
    }

    const payload = parseJwtPayload(token);

    if (!payload) {
      setError('Invalid JWT structure. Please check your token.');
      return;
    }

    const roles = payload.roles || [];
    const role = roles.includes('ADMIN') ? 'ADMIN' : 'CUSTOMER';
    const subject = payload.sub || 'user';

    onLogin(token, role, subject);
  };

  return (
    <main className="ps-auth">
      <style>{`
        .ps-auth {
          min-height: 100vh;
          width: 100%;
          display: flex;
          align-items: center;
          justify-content: center;
          padding: 32px 16px;
          box-sizing: border-box;
          position: relative;
          overflow: hidden;
          background: #0d1322;
          color: #dde2f8;
          font-family: Inter, system-ui, sans-serif;
        }

        .ps-auth *, .ps-auth *::before, .ps-auth *::after {
          box-sizing: border-box;
        }

        .ps-auth::before {
          content: "";
          position: absolute;
          width: 500px;
          height: 500px;
          border-radius: 50%;
          background: rgba(77, 142, 255, .12);
          filter: blur(100px);
          top: -220px;
          left: -180px;
          pointer-events: none;
        }

        .ps-auth::after {
          content: "";
          position: absolute;
          width: 400px;
          height: 400px;
          border-radius: 50%;
          background: rgba(45, 217, 244, .10);
          filter: blur(100px);
          bottom: -180px;
          right: -140px;
          pointer-events: none;
        }

        .ps-auth-grid {
          position: absolute;
          inset: 0;
          pointer-events: none;
          opacity: .45;
          background-image:
            linear-gradient(rgba(45,217,244,.035) 1px, transparent 1px),
            linear-gradient(90deg, rgba(45,217,244,.035) 1px, transparent 1px);
          background-size: 32px 32px;
        }

        .ps-auth-card {
          position: relative;
          z-index: 1;
          width: 100%;
          max-width: 510px;
          padding: 36px;
          border-radius: 12px;
          border: 1px solid rgba(140,144,159,.25);
          background: rgba(25,31,47,.94);
          backdrop-filter: blur(20px);
          box-shadow: 0 25px 80px rgba(0,0,0,.35);
        }

        .ps-auth-header {
          text-align: center;
          margin-bottom: 28px;
        }

        .ps-auth-logo {
          width: 54px;
          height: 54px;
          display: flex;
          align-items: center;
          justify-content: center;
          margin: 0 auto 16px;
          border-radius: 12px;
          background: rgba(77,142,255,.16);
          border: 1px solid rgba(77,142,255,.25);
          color: #adc6ff;
          font-size: 27px;
          font-weight: 700;
        }

        .ps-auth-header h1 {
          margin: 0 0 8px;
          font-size: 27px;
          font-weight: 650;
          letter-spacing: -.7px;
          color: #f1f5ff;
        }

        .ps-auth-header p {
          margin: 0;
          color: #a4aec5;
          font-size: 13px;
          line-height: 1.6;
        }

        .ps-auth-banner {
          display: flex;
          align-items: center;
          justify-content: space-between;
          gap: 10px;
          padding: 12px;
          margin-bottom: 22px;
          border-radius: 7px;
          border: 1px solid rgba(93,230,255,.2);
          background: rgba(36,42,58,.8);
          color: #5de6ff;
          font-size: 12px;
        }

        .ps-auth-version {
          white-space: nowrap;
          padding: 4px 8px;
          border-radius: 20px;
          background: rgba(93,230,255,.1);
          font-size: 10px;
        }

        .ps-auth-tabs {
          display: grid;
          grid-template-columns: 1fr 1fr;
          gap: 5px;
          padding: 5px;
          margin-bottom: 20px;
          border-radius: 8px;
          background: #151b2b;
        }

        .ps-auth-tab {
          border: 0;
          border-radius: 6px;
          padding: 12px 8px;
          background: transparent;
          color: #aeb8cc;
          cursor: pointer;
          font-size: 12px;
          font-weight: 600;
          transition: .2s;
        }

        .ps-auth-tab.active {
          background: #adc6ff;
          color: #002e6a;
          box-shadow: 0 3px 12px rgba(77,142,255,.15);
        }

        .ps-auth-tab.active.admin {
          background: #5de6ff;
          color: #00363e;
        }

        .ps-auth-section-title {
          margin: 0 0 7px;
          color: #e5ebfa;
          font-size: 14px;
          font-weight: 600;
        }

        .ps-auth-description {
          margin: 0 0 16px;
          color: #9ba7bd;
          font-size: 12px;
          line-height: 1.6;
        }

        .ps-auth-quick-button {
          width: 100%;
          display: flex;
          flex-direction: column;
          align-items: flex-start;
          gap: 5px;
          padding: 15px;
          border: 1px solid rgba(140,144,159,.22);
          border-radius: 8px;
          background: #242a3a;
          color: #e5ebfa;
          text-align: left;
          cursor: pointer;
          transition: .2s;
        }

        .ps-auth-quick-button:hover:not(:disabled) {
          border-color: #5de6ff;
          background: #2f3445;
          transform: translateY(-1px);
        }

        .ps-auth-quick-button:disabled {
          opacity: .55;
          cursor: not-allowed;
        }

        .ps-auth-quick-button strong {
          color: #adc6ff;
          font-size: 13px;
        }

        .ps-auth-quick-button.admin strong {
          color: #5de6ff;
        }

        .ps-auth-quick-button span {
          color: #929db2;
          font-size: 11px;
        }

        .ps-auth-primary {
          width: 100%;
          margin-top: 16px;
          padding: 14px 16px;
          border: 0;
          border-radius: 7px;
          background: #adc6ff;
          color: #002e6a;
          font-size: 13px;
          font-weight: 700;
          cursor: pointer;
          transition: .2s;
        }

        .ps-auth-primary:hover:not(:disabled) {
          background: #d8e2ff;
          box-shadow: 0 0 22px rgba(77,142,255,.22);
        }

        .ps-auth-primary:disabled {
          opacity: .55;
          cursor: not-allowed;
        }

        .ps-auth-advanced {
          width: 100%;
          margin-top: 22px;
          padding: 14px 0 0;
          border: 0;
          border-top: 1px solid rgba(140,144,159,.2);
          background: transparent;
          color: #aeb8cc;
          text-align: left;
          font-size: 12px;
          cursor: pointer;
        }

        .ps-auth-advanced:hover {
          color: #5de6ff;
        }

        .ps-auth-textarea {
          display: block;
          width: 100%;
          min-height: 95px;
          margin-top: 13px;
          padding: 13px;
          resize: vertical;
          border: 1px solid rgba(140,144,159,.35);
          border-radius: 7px;
          outline: none;
          background: #080e1d;
          color: #5de6ff;
          font-family: monospace;
          font-size: 12px;
        }

        .ps-auth-textarea:focus {
          border-color: #5de6ff;
          box-shadow: 0 0 0 2px rgba(93,230,255,.08);
        }

        .ps-auth-error {
          margin-bottom: 16px;
          padding: 12px;
          border: 1px solid rgba(255,100,100,.25);
          border-radius: 7px;
          background: rgba(147,0,10,.18);
          color: #ffb4ab;
          font-size: 12px;
          line-height: 1.5;
        }

        .ps-auth-footer {
          display: flex;
          align-items: center;
          justify-content: space-between;
          gap: 10px;
          margin-top: 25px;
          padding-top: 16px;
          border-top: 1px solid rgba(140,144,159,.2);
          color: #929db2;
          font-size: 10px;
        }

        .ps-auth-status {
          display: flex;
          align-items: center;
          gap: 7px;
        }

        .ps-auth-dot {
          width: 7px;
          height: 7px;
          border-radius: 50%;
          background: #5de6ff;
          box-shadow: 0 0 9px rgba(93,230,255,.7);
        }

        .ps-auth-loading {
          text-align: center;
          color: #aeb8cc;
          padding: 40px 10px;
          font-size: 13px;
        }

        .ps-auth-spinner {
          width: 25px;
          height: 25px;
          margin: 0 auto 14px;
          border: 2px solid rgba(173,198,255,.2);
          border-top-color: #adc6ff;
          border-radius: 50%;
          animation: ps-auth-spin .8s linear infinite;
        }

        @keyframes ps-auth-spin {
          to { transform: rotate(360deg); }
        }

        @media (max-width: 520px) {
          .ps-auth {
            padding: 16px 12px;
          }

          .ps-auth-card {
            padding: 24px 18px;
          }

          .ps-auth-header h1 {
            font-size: 23px;
          }

          .ps-auth-banner {
            align-items: flex-start;
            font-size: 11px;
          }

          .ps-auth-footer {
            flex-direction: column;
            align-items: flex-start;
          }
        }

        @media (prefers-reduced-motion: reduce) {
          .ps-auth-spinner {
            animation: none;
          }
          .ps-auth-quick-button,
          .ps-auth-primary {
            transition: none;
          }
        }
      `}</style>

      <div className="ps-auth-grid" />

      <section className="ps-auth-card">
        <header className="ps-auth-header">
          <div className="ps-auth-logo">P</div>
          <h1>Welcome to PayStock</h1>
          <p>
            Multi-Runtime Microservices
            <br />
            E-Commerce Platform
          </p>
        </header>

        {hasDevToken === null ? (
          <div className="ps-auth-loading">
            <div className="ps-auth-spinner" />
            Checking PayStock environment...
          </div>
        ) : (
          <>
            {hasDevToken && (
              <div className="ps-auth-banner">
                <span>● Development Mode — Quick Sign-in Available</span>
                <span className="ps-auth-version">DEV</span>
              </div>
            )}

            {error && (
              <div className="ps-auth-error" role="alert">
                {error}
              </div>
            )}

            {hasDevToken ? (
              <>
                <div className="ps-auth-tabs">
                  <button
                    type="button"
                    className={`ps-auth-tab ${
                      selectedRole === 'CUSTOMER' ? 'active' : ''
                    }`}
                    onClick={() => {
                      setSelectedRole('CUSTOMER');
                      setError(null);
                    }}
                  >
                    ◉ Customer Portal
                  </button>

                  <button
                    type="button"
                    className={`ps-auth-tab ${
                      selectedRole === 'ADMIN' ? 'active admin' : ''
                    }`}
                    onClick={() => {
                      setSelectedRole('ADMIN');
                      setError(null);
                    }}
                  >
                    ◈ Admin / Cluster
                  </button>
                </div>

                <h3 className="ps-auth-section-title">
                  {selectedRole === 'CUSTOMER'
                    ? 'Customer Access'
                    : 'Administrator Access'}
                </h3>

                <p className="ps-auth-description">
                  {selectedRole === 'CUSTOMER'
                    ? 'Access the PayStock storefront, browse products, manage your cart and track orders.'
                    : 'Access the administrative workspace to manage products, inventory and orders.'}
                </p>

                <button
                  type="button"
                  className={`ps-auth-quick-button ${
                    selectedRole === 'ADMIN' ? 'admin' : ''
                  }`}
                  disabled={loading}
                  onClick={() => handleDevSignIn(selectedRole)}
                >
                  <strong>
                    {loading
                      ? 'Authenticating...'
                      : `Continue as ${selectedRole}`}
                  </strong>
                  <span>
                    Development JWT · test-user
                  </span>
                </button>

                <button
                  type="button"
                  className="ps-auth-primary"
                  disabled={loading}
                  onClick={() => handleDevSignIn(selectedRole)}
                >
                  {loading ? 'Authenticating Session...' : 'Authenticate Session →'}
                </button>

                <button
                  type="button"
                  className="ps-auth-advanced"
                  onClick={() => setJwtOpen(!jwtOpen)}
                  aria-expanded={jwtOpen}
                >
                  {jwtOpen ? '⌄' : '›'} Advanced: Custom JWT Bearer Token
                </button>

                {jwtOpen && (
                  <form onSubmit={handleManualSubmit}>
                    <textarea
                      className="ps-auth-textarea"
                      value={manualToken}
                      onChange={(event) => setManualToken(event.target.value)}
                      placeholder="Paste your JWT bearer token here..."
                      rows={4}
                    />

                    <button
                      type="submit"
                      className="ps-auth-primary"
                    >
                      Authenticate with JWT →
                    </button>
                  </form>
                )}
              </>
            ) : (
              <>
                <h3 className="ps-auth-section-title">
                  Production Authentication
                </h3>

                <p className="ps-auth-description">
                  Development sign-in is unavailable. Enter a valid JWT
                  bearer token to continue.
                </p>

                <form onSubmit={handleManualSubmit}>
                  <textarea
                    className="ps-auth-textarea"
                    value={manualToken}
                    onChange={(event) => setManualToken(event.target.value)}
                    placeholder="eyJhbGciOi..."
                    rows={5}
                    required
                  />

                  <button
                    type="submit"
                    className="ps-auth-primary"
                  >
                    Authenticate Session →
                  </button>
                </form>
              </>
            )}

            <footer className="ps-auth-footer">
              <span className="ps-auth-status">
                <span className="ps-auth-dot" />
                PayStock Authentication
              </span>
              <span>JWT Bearer Authentication</span>
            </footer>
          </>
        )}
      </section>
    </main>
  );
};
