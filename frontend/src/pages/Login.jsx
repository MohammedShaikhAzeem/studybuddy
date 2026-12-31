import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Login() {
  const [mode, setMode] = useState('login');
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const { login, register } = useAuth();
  const navigate = useNavigate();
  const isSignup = mode === 'signup';

  function switchMode(next) {
    setMode(next);
    setError('');
  }

  function validate() {
    if (isSignup && fullName.trim().length < 2) return 'Please enter your full name.';
    if (!/^\d{10}$/.test(phone)) return 'Enter a valid 10 digit phone number.';
    if (!password) return 'Please enter your password.';
    if (isSignup && password.length < 6) return 'Password must be at least 6 characters.';
    if (isSignup && password !== confirm) return 'Passwords do not match.';
    return '';
  }

  async function handleSubmit(e) {
    e.preventDefault();
    const problem = validate();
    if (problem) {
      setError(problem);
      return;
    }
    setLoading(true);
    setError('');
    try {
      if (isSignup) await register(fullName.trim(), phone, password);
      else await login(phone, password);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="auth-page">
      <form className="auth-card" onSubmit={handleSubmit} noValidate>
        <div className="brand">
          <span className="brand-mark">✦</span> StudyBuddy
        </div>
        <h1 className="auth-title">{isSignup ? 'Create your account' : 'Welcome back'}</h1>
        <p className="auth-sub">
          {isSignup ? 'Start your learning journey today' : 'Your AI mentor is ready for you'}
        </p>

        <div className="tabs">
          <button type="button" className={`tab ${!isSignup ? 'active' : ''}`} onClick={() => switchMode('login')}>
            Login
          </button>
          <button type="button" className={`tab ${isSignup ? 'active' : ''}`} onClick={() => switchMode('signup')}>
            Sign up
          </button>
        </div>

        {error && <div className="form-error">{error}</div>}

        {isSignup && (
          <div className="field">
            <label htmlFor="fullName">Full name</label>
            <input id="fullName" value={fullName} onChange={(e) => setFullName(e.target.value)}
                   placeholder="Your full name" autoComplete="name" />
          </div>
        )}

        <div className="field">
          <label htmlFor="phone">Phone number</label>
          <div className="phone-row">
            <span className="phone-code">+91</span>
            <input id="phone" value={phone} inputMode="numeric" placeholder="98765 43210"
                   autoComplete="tel-national"
                   onChange={(e) => setPhone(e.target.value.replace(/\D/g, '').slice(0, 10))} />
          </div>
        </div>

        <div className="field">
          <label htmlFor="password">Password</label>
          <input id="password" type="password" value={password} placeholder="••••••••"
                 autoComplete={isSignup ? 'new-password' : 'current-password'}
                 onChange={(e) => setPassword(e.target.value)} />
        </div>

        {isSignup && (
          <div className="field">
            <label htmlFor="confirm">Confirm password</label>
            <input id="confirm" type="password" value={confirm} placeholder="••••••••"
                   autoComplete="new-password" onChange={(e) => setConfirm(e.target.value)} />
          </div>
        )}

        <button className="btn-primary" type="submit" disabled={loading}>
          {loading ? 'Please wait...' : isSignup ? 'Create account' : 'Login'}
        </button>
      </form>
    </div>
  );
}