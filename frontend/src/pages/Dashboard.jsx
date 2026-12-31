import { useEffect, useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { request } from '../api/client';

export default function Dashboard() {
  const { user, logout } = useAuth();
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    request('/api/dashboard')
      .then(setData)
      .catch((e) => setError(e.message));
  }, []);

  return (
    <div style={{ padding: 24 }}>
      <h1>Welcome, {user.fullName}</h1>
      <button onClick={logout}>Log out</button>
      {error && <p style={{ color: 'crimson' }}>{error}</p>}
      {data && <pre>{JSON.stringify(data, null, 2)}</pre>}
    </div>
  );
}