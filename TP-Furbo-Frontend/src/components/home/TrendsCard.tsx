import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getWeeklyTrends } from '../../api/homeService';
import type { WeeklyTrends, TrendItem } from '../../types/home';
import { PriceChange } from '../PriceChange';

export const TrendsCard: React.FC = () => {
  const [trends, setTrends] = useState<WeeklyTrends | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [tab, setTab] = useState<'risers' | 'fallers'>('risers');

  useEffect(() => {
    getWeeklyTrends()
      .then((res) => {
        setTrends(res);
        setLoading(false);
      })
      .catch((err) => {
        const msg = err.response?.data?.message ?? err.response?.data ?? 'Error al cargar tendencias';
        setError(typeof msg === 'string' ? msg : 'Error al cargar tendencias');
        setLoading(false);
      });
  }, []);

  const items = tab === 'risers' ? (trends?.risers ?? []) : (trends?.fallers ?? []);

  return (
    <div className="card" style={{ display: 'flex', flexDirection: 'column', justifyContent: 'space-between', height: '100%', boxSizing: 'border-box' }}>
      <div>
        <h3 style={{ marginTop: 0 }}>Tendencias de la semana</h3>
        <p style={{ fontSize: '12.5px', color: 'var(--color-text-muted)', marginTop: '-4px', marginBottom: '12px' }}>
          Ideas según estadísticas: muestran la tendencia reciente, no garantizan ganancias.
        </p>

        <div style={{ display: 'flex', gap: '8px', marginBottom: '12px' }}>
          <button
            className={`btn ${tab === 'risers' ? 'btn-primary' : ''}`}
            style={{ fontSize: '13px', padding: '4px 12px', background: tab === 'risers' ? undefined : 'var(--color-border)', color: tab === 'risers' ? undefined : 'var(--color-text)' }}
            onClick={() => setTab('risers')}
          >
            Subas
          </button>
          <button
            className={`btn ${tab === 'fallers' ? 'btn-primary' : ''}`}
            style={{ fontSize: '13px', padding: '4px 12px', background: tab === 'fallers' ? undefined : 'var(--color-border)', color: tab === 'fallers' ? undefined : 'var(--color-text)' }}
            onClick={() => setTab('fallers')}
          >
            Bajas
          </button>
        </div>

        {loading && <p style={{ color: 'var(--color-text-muted)' }}>Cargando…</p>}
        {error && <p style={{ color: 'var(--color-negative)', fontSize: '13px' }}>{error}</p>}
        {!loading && !error && items.length === 0 && (
          <p style={{ color: 'var(--color-text-muted)', fontStyle: 'italic' }}>Todavía no hay una semana de historial con la estrategia activa.</p>
        )}
        {!loading && !error && items.length > 0 && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            {items.map((item: TrendItem) => {
              const refDateFormatted = item.referenceDate ? new Date(item.referenceDate).toLocaleString('es-AR') : '—';
              const tooltip = `Comparado con la cotización del ${refDateFormatted} (${item.strategyCode} v${item.strategyVersion})`;
              return (
                <div
                  key={item.playerId}
                  title={tooltip}
                  style={{ padding: '8px', background: 'var(--color-bg)', borderRadius: 'var(--radius-sm)', border: '1px solid var(--color-border)', fontSize: '13px' }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <div>
                      <Link to={`/players/${item.playerId}`} style={{ color: 'var(--color-primary)', textDecoration: 'none', fontWeight: 500 }}>
                        {item.name}
                      </Link>
                      <span style={{ color: 'var(--color-text-muted)', marginLeft: '6px' }}>({item.team})</span>
                    </div>
                    <PriceChange variationPercent={item.variationPercent} nullAsDash />
                  </div>
                  <div style={{ fontSize: '12px', color: 'var(--color-text-muted)', marginTop: '4px' }}>
                    {item.previousPrice.toFixed(2)} → {item.currentPrice.toFixed(2)} créditos · score {item.previousScore.toFixed(2)} → {item.currentScore.toFixed(2)}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
