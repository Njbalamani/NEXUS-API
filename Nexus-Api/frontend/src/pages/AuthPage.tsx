import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Activity, ArrowRight, LockKeyhole, Mail, UserRound, Building2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export function AuthPage({ mode }: { mode: 'login' | 'register' }) {
  const { login, register } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [organizationName, setOrganizationName] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const isLogin = mode === 'login';

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setBusy(true);
    try {
      if (isLogin) await login(email, password);
      else await register(email, password, fullName, organizationName);
      navigate('/dashboard');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Authentication failed');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-screen">
      <div className="auth-visual">
        <div className="brand large"><div className="brand-mark"><Activity size={28} /></div><div><strong>NEXUSAPI</strong><span>Enterprise API Platform</span></div></div>
        <h2>Ship APIs with confidence.</h2>
        <p>Publish, secure, monitor, version and monetize your entire API ecosystem from one control plane.</p>
        <div className="visual-grid">
          <div><span>Gateway</span><strong>Zero-trust routing</strong></div>
          <div><span>Analytics</span><strong>Real-time telemetry</strong></div>
          <div><span>Security</span><strong>JWT · HMAC · API keys</strong></div>
          <div><span>Governance</span><strong>Approvals & audit</strong></div>
        </div>
      </div>
      <div className="auth-panel">
        <form className="auth-form" onSubmit={submit}>
          <div className="eyebrow">{isLogin ? 'WELCOME BACK' : 'CREATE WORKSPACE'}</div>
          <h1>{isLogin ? 'Sign in to NEXUSAPI' : 'Start building'}</h1>
          <p className="muted">{isLogin ? 'Use your platform credentials to continue.' : 'Register your organization and become its owner.'}</p>
          {error && <div className="error-banner">{error}</div>}
          {!isLogin && (
            <>
              <label>Full name<div className="input-icon"><UserRound size={16} /><input value={fullName} onChange={e => setFullName(e.target.value)} required placeholder="Ada Lovelace" /></div></label>
              <label>Organization<div className="input-icon"><Building2 size={16} /><input value={organizationName} onChange={e => setOrganizationName(e.target.value)} placeholder="Acme Corp" /></div></label>
            </>
          )}
          <label>Email<div className="input-icon"><Mail size={16} /><input type="email" value={email} onChange={e => setEmail(e.target.value)} required placeholder="you@company.com" /></div></label>
          <label>Password<div className="input-icon"><LockKeyhole size={16} /><input type="password" value={password} onChange={e => setPassword(e.target.value)} required minLength={isLogin ? 1 : 8} placeholder="At least 8 characters" /></div></label>
          <button className="primary-button full" disabled={busy} type="submit">{busy ? 'Please wait…' : isLogin ? 'Sign in' : 'Create account'} <ArrowRight size={16} /></button>
          <div className="auth-switch">
            {isLogin ? <>New to NEXUSAPI? <Link to="/register">Create an account</Link></> : <>Already registered? <Link to="/login">Sign in</Link></>}
          </div>
        </form>
      </div>
    </div>
  );
}
