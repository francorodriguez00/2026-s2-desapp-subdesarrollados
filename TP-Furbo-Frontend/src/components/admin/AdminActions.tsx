import React, { useState } from 'react';
import { startPlayersSync, recalculateQuotes } from '../../api/adminService';

interface AdminActionsProps {
  busy: boolean;
  busyDesc?: string;
  onTriggered: () => void;
  embedded?: boolean;
}

export const AdminActions: React.FC<AdminActionsProps> = ({ busy, busyDesc, onTriggered, embedded = false }) => {
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const handlePlayersSync = async () => {
    const confirmed = window.confirm(
      "Esto trae los jugadores de football-data, abre Chrome para scrapear WhoScored (5 ligas), reemplaza el cache, lo importa y recalcula las cotizaciones. Puede tardar más de 30 minutos. ¿Continuar?"
    );
    if (!confirmed) return;

    setError(null);
    setSuccess(null);
    try {
      await startPlayersSync();
      setSuccess("Proceso de actualización de jugadores iniciado.");
      onTriggered();
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al iniciar actualización de jugadores');
      setError(errorText ?? 'Error al iniciar actualización de jugadores');
    }
  };

  const handleRecalculate = async () => {
    setError(null);
    setSuccess(null);
    try {
      await recalculateQuotes();
      setSuccess("Recálculo de cotizaciones iniciado.");
      onTriggered();
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al iniciar recálculo');
      setError(errorText ?? 'Error al iniciar recálculo');
    }
  };

  return (
    <div className={embedded ? '' : "card"} style={{ marginBottom: embedded ? 0 : 'var(--space-md)' }}>
      {embedded ? (
        <h4 style={{ fontSize: '1.1rem', margin: '0 0 12px 0' }}>Acciones Administrativas</h4>
      ) : (
        <h3>Acciones Administrativas</h3>
      )}
      {error && <p style={{ color: 'var(--color-negative)', marginBottom: '10px', fontSize: '13px' }}>{error}</p>}
      {success && <p style={{ color: 'var(--color-positive)', marginBottom: '10px', fontSize: '13px' }}>{success}</p>}

      <div style={{ display: 'flex', gap: '12px', alignItems: 'center', flexWrap: 'wrap' }}>
        <button
          className="btn btn-primary"
          onClick={handlePlayersSync}
          disabled={busy}
        >
          Actualizar jugadores
        </button>

        <button
          className="btn btn-primary"
          onClick={handleRecalculate}
          disabled={busy}
        >
          Recalcular cotizaciones
        </button>

        {busy && (
          <span style={{ color: 'var(--color-text-muted)', fontSize: '13px', fontStyle: 'italic' }}>
            Hay un proceso en curso: {busyDesc || 'Proceso activo'}
          </span>
        )}
      </div>
    </div>
  );
};
