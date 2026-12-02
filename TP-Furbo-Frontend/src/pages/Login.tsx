import { useState } from 'react';
import { login } from '../api/authService';
import { useNavigate } from 'react-router-dom';

export default function Login() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const navigate = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await login({ email, password });
      navigate('/');
    } catch {
      setError('Contraseña o Usuario incorrectos');
    }
  };

  return (
    <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', minHeight: '100vh', padding: '16px' }}>
      <form onSubmit={handleSubmit} className="card" style={{ display: 'flex', flexDirection: 'column', width: '100%', maxWidth: '400px', gap: '16px', padding: '32px' }}>
        <h1 style={{ textAlign: 'center', margin: '0 0 8px 0', borderBottom: 'none' }}>Login</h1>
        {error && <p style={{ color: 'var(--color-negative)', textAlign: 'center', margin: 0 }}>{error}</p>}
        <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
          <label style={{ fontWeight: 500, fontSize: '14px' }}>Email</label>
          <input className="input-field" type="email" placeholder="tu@email.com" style={{ padding: '12px 16px', fontSize: '15px', width: '100%', boxSizing: 'border-box' }} onChange={(e) => setEmail(e.target.value)} required />
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
          <label style={{ fontWeight: 500, fontSize: '14px' }}>Contraseña</label>
          <input className="input-field" type="password" placeholder="••••••••" minLength={4} style={{ padding: '12px 16px', fontSize: '15px', width: '100%', boxSizing: 'border-box' }} onChange={(e) => setPassword(e.target.value)} required />
        </div>
        <button type="submit" className="btn btn-primary" style={{ padding: '14px', fontSize: '16px', fontWeight: 600, marginTop: '8px', width: '100%' }}>Entrar</button>
        <p style={{ marginTop: '12px', textAlign: 'center', fontSize: '14px' }}>
          ¿No tenés cuenta? <a href="/register" style={{ color: 'var(--color-primary)', textDecoration: 'none', fontWeight: 500 }}>Registrate</a>
        </p>
      </form>
    </div>
  );
}
