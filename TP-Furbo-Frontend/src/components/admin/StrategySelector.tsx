import React, { useEffect, useState } from 'react';
import { getStrategies, activateStrategy } from '../../api/adminService';
import type { StrategyConfig } from '../../types/admin';

interface StrategySelectorProps {
  jobsVersion: number;
  embedded?: boolean;
}

export const StrategySelector: React.FC<StrategySelectorProps> = ({ jobsVersion, embedded = false }) => {
  const [strategies, setStrategies] = useState<StrategyConfig[]>([]);
  const [selectedKey, setSelectedKey] = useState<string>('');
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const fetchStrategies = async () => {
    try {
      setLoading(true);
      const data = await getStrategies();
      const sorted = [...data].sort((a, b) => {
        if (a.strategyCode !== b.strategyCode) {
          return a.strategyCode.localeCompare(b.strategyCode);
        }
        return a.version - b.version;
      });
      setStrategies(sorted);
      const active = sorted.find(s => s.active);
      if (active) {
        setSelectedKey(`${active.strategyCode}:${active.version}`);
      }
      setError(null);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al cargar estrategias');
      setError(errorText ?? 'Error al cargar estrategias');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchStrategies();
  }, [jobsVersion]);

  const handleChange = async (e: React.ChangeEvent<HTMLSelectElement>) => {
    const newKey = e.target.value;
    const [strategyCode, versionStr] = newKey.split(':');
    const version = Number(versionStr);

    const previousKey = selectedKey;
    setSelectedKey(newKey);
    setError(null);
    setSuccess(null);

    try {
      await activateStrategy(strategyCode, version);
      setSuccess(`Estrategia activa: ${strategyCode} v${version}.`);
      await fetchStrategies();
    } catch (err: unknown) {
      setSelectedKey(previousKey);
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al activar estrategia');
      setError(errorText ?? 'Error al activar estrategia');
    }
  };

  if (loading && strategies.length === 0) {
    return <div className={embedded ? '' : "card"} style={{ marginBottom: embedded ? 0 : 'var(--space-md)' }}><p>Cargando estrategias...</p></div>;
  }

  return (
    <div className={embedded ? '' : "card"} style={{ marginBottom: embedded ? 0 : 'var(--space-md)' }}>
      {embedded ? (
        <h4 style={{ fontSize: '1.1rem', margin: '0 0 12px 0' }}>Estrategia de Valorización Activa</h4>
      ) : (
        <h3>Estrategia de Valorización Activa</h3>
      )}
      {error && <p style={{ color: 'var(--color-negative)', marginBottom: '8px', fontSize: '13px' }}>{error}</p>}
      {success && <p style={{ color: 'var(--color-positive)', marginBottom: '8px', fontSize: '13px' }}>{success}</p>}

      <div style={{ display: 'flex', flexDirection: 'column', gap: '8px', maxWidth: '400px' }}>
        <select
          className="input-field"
          value={selectedKey}
          onChange={handleChange}
        >
          {strategies.map(s => {
            const key = `${s.strategyCode}:${s.version}`;
            return (
              <option key={s.id} value={key}>
                {s.strategyCode} v{s.version} {s.active ? '(Activa)' : ''}
              </option>
            );
          })}
        </select>
        <span style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>
          La estrategia activa se usa en el próximo recálculo.
        </span>
      </div>
    </div>
  );
};
