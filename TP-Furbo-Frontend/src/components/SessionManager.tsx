import { useEffect, useState } from 'react';
import api from '../api/axiosConfig';

export function SessionManager() {
  const [showModal, setShowModal] = useState(false);

  const parseJwt = (token: string) => {
    try {
      const base64Url = token.split('.')[1];
      const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
      const jsonPayload = decodeURIComponent(atob(base64).split('').map(c => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2)).join(''));
      return JSON.parse(jsonPayload);
    } catch {
      return null;
    }
  };

  const checkExpiration = async () => {
    const token = sessionStorage.getItem('token');
    if (!token) return;
    const payload = parseJwt(token);
    if (!payload || !payload.exp) return;

    const expiresAt = payload.exp * 1000;
    const timeLeft = expiresAt - Date.now();

    if (timeLeft <= 0) {
      sessionStorage.clear();
      sessionStorage.setItem('sessionError', 'Tu sesión expiró, volvé a ingresar');
      window.location.href = '/login';
    } else if (timeLeft <= 120000) { // 2 minutes
      const lastActivity = Number(sessionStorage.getItem('lastActivity') || Date.now());
      if (Date.now() - lastActivity < 180000) {
        try {
          const { data } = await api.post('/auth/refresh');
          sessionStorage.setItem('token', data.token);
          if (data.name) sessionStorage.setItem('name', data.name);
          if (data.email) sessionStorage.setItem('email', data.email);
          sessionStorage.setItem('isSuperuser', String(data.isSuperuser === true));
          setShowModal(false);
          return;
        } catch {
          // If refresh fails, show modal
        }
      }
      setShowModal(true);
    } else {
      setShowModal(false);
    }
  };

  useEffect(() => {
    const updateActivity = () => sessionStorage.setItem('lastActivity', String(Date.now()));
    window.addEventListener('click', updateActivity);
    window.addEventListener('keydown', updateActivity);

    const interval = setInterval(checkExpiration, 15000);

    const handleVisibility = () => {
      if (document.visibilityState === 'visible') {
        checkExpiration();
      }
    };
    document.addEventListener('visibilitychange', handleVisibility);

    return () => {
      window.removeEventListener('click', updateActivity);
      window.removeEventListener('keydown', updateActivity);
      clearInterval(interval);
      document.removeEventListener('visibilitychange', handleVisibility);
    };
  }, []);

  const handleContinue = async () => {
    try {
      const { data } = await api.post('/auth/refresh');
      sessionStorage.setItem('token', data.token);
      if (data.name) sessionStorage.setItem('name', data.name);
      if (data.email) sessionStorage.setItem('email', data.email);
      sessionStorage.setItem('isSuperuser', String(data.isSuperuser === true));
      setShowModal(false);
    } catch {
      sessionStorage.clear();
      sessionStorage.setItem('sessionError', 'Tu sesión expiró, volvé a ingresar');
      window.location.href = '/login';
    }
  };

  const handleLogout = () => {
    sessionStorage.clear();
    window.location.href = '/login';
  };

  if (!showModal) return null;

  return (
    <div style={{
      position: 'fixed', top: 0, left: 0, right: 0, bottom: 0,
      backgroundColor: 'rgba(0,0,0,0.5)', display: 'flex', justifyContent: 'center', alignItems: 'center', zIndex: 9999
    }}>
      <div className="card" style={{ maxWidth: '400px', width: '100%', padding: '24px', textAlign: 'center', background: 'var(--color-surface, #fff)' }}>
        <h3>Tu sesión está por vencer</h3>
        <p style={{ margin: '16px 0', color: 'var(--color-text-muted, #64748b)' }}>
          Inactividad detectada. ¿Querés continuar con la sesión abierta?
        </p>
        <div style={{ display: 'flex', gap: '12px', justifyContent: 'center' }}>
          <button className="btn btn-primary" onClick={handleContinue}>Continuar</button>
          <button className="btn" onClick={handleLogout} style={{ backgroundColor: 'var(--color-negative, #ef4444)', color: '#fff' }}>Cerrar sesión</button>
        </div>
      </div>
    </div>
  );
}
