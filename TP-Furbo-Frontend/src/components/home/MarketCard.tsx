import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getMarketMovers } from '../../api/homeService';
import type { MarketMovers, Opportunity, MostTraded } from '../../types/home';

export const MarketCard: React.FC = () => {
  const [market, setMarket] = useState<MarketMovers | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [tab, setTab] = useState<'opportunities' | 'mostTraded'>('opportunities');

  const fetchMarket = async () => {
    try {
      setLoading(true);
      const res = await getMarketMovers();
      setMarket(res);
      setError(null);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al cargar mercado');
      setError(errorText ?? 'Error al cargar mercado');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchMarket();
  }, []);

  const opportunities = market?.opportunities ?? [];
  const mostTraded = market?.mostTraded ?? [];

  return (
    <div className="card" style={{ display: 'flex', flexDirection: 'column', justifyContent: 'space-between', height: '100%', boxSizing: 'border-box' }}>
      <div>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '8px' }}>
          <h3 style={{ margin: 0 }}>Mercado</h3>
          <button
            className="btn"
            style={{ fontSize: '12px', padding: '4px 8px', background: 'var(--color-border)', color: 'var(--color-text)' }}
            onClick={fetchMarket}
            disabled={loading}
          >
            {loading ? 'Actualizando…' : 'Actualizar'}
          </button>
        </div>

        <div style={{ display: 'flex', gap: '8px', marginBottom: '12px' }}>
          <button
            className={`btn ${tab === 'opportunities' ? 'btn-primary' : ''}`}
            style={{ fontSize: '13px', padding: '4px 12px', background: tab === 'opportunities' ? undefined : 'var(--color-border)', color: tab === 'opportunities' ? undefined : 'var(--color-text)' }}
            onClick={() => setTab('opportunities')}
          >
            Oportunidades
          </button>
          <button
            className={`btn ${tab === 'mostTraded' ? 'btn-primary' : ''}`}
            style={{ fontSize: '13px', padding: '4px 12px', background: tab === 'mostTraded' ? undefined : 'var(--color-border)', color: tab === 'mostTraded' ? undefined : 'var(--color-text)' }}
            onClick={() => setTab('mostTraded')}
          >
            Más operados
          </button>
        </div>

        {loading && !market && <p style={{ color: 'var(--color-text-muted)' }}>Cargando…</p>}
        {error && <p style={{ color: 'var(--color-negative)', fontSize: '13px' }}>{error}</p>}

        {!loading && !error && tab === 'opportunities' && (
          <>
            {opportunities.length === 0 ? (
              <p style={{ color: 'var(--color-text-muted)', fontStyle: 'italic' }}>
                No hay ofertas por debajo de la cotización (umbral {market?.discountThresholdPercent ?? 5}%).
              </p>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                {opportunities.map((opp: Opportunity) => (
                  <div
                    key={`${opp.playerId}-${opp.askPrice}`}
                    style={{ padding: '8px', background: 'var(--color-bg)', borderRadius: 'var(--radius-sm)', border: '1px solid var(--color-border)', fontSize: '13px', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}
                  >
                    <div>
                      <div>
                        <Link to={`/players/${opp.playerId}`} style={{ color: 'var(--color-primary)', textDecoration: 'none', fontWeight: 500 }}>
                          {opp.name}
                        </Link>
                        <span style={{ color: 'var(--color-text-muted)', marginLeft: '6px' }}>({opp.team})</span>
                      </div>
                      <div style={{ marginTop: '2px' }}>
                        {opp.askPrice.toFixed(2)} en vez de {opp.currentPrice.toFixed(2)} créditos{' '}
                        <span style={{ color: 'var(--color-positive)', fontWeight: 'bold' }}>(-{opp.discountPercent.toFixed(2)}%)</span>
                      </div>
                      <div style={{ fontSize: '12px', color: 'var(--color-text-muted)', marginTop: '2px' }}>
                        {opp.availableQuantity === 1 ? '1 token disponible' : `${opp.availableQuantity} tokens disponibles`}
                      </div>
                    </div>
                    <Link to={`/market?playerId=${opp.playerId}`} className="btn btn-primary" style={{ fontSize: '12px', padding: '4px 8px', textDecoration: 'none', whiteSpace: 'nowrap' }}>
                      Comprar
                    </Link>
                  </div>
                ))}
              </div>
            )}
          </>
        )}

        {!loading && !error && tab === 'mostTraded' && (
          <>
            {mostTraded.length === 0 ? (
              <p style={{ color: 'var(--color-text-muted)', fontStyle: 'italic' }}>
                No hubo operaciones en los últimos {market?.periodDays ?? 7} días.
              </p>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                {mostTraded.map((item: MostTraded) => (
                  <div
                    key={item.playerId}
                    style={{ padding: '8px', background: 'var(--color-bg)', borderRadius: 'var(--radius-sm)', border: '1px solid var(--color-border)', fontSize: '13px' }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                      <div>
                        <Link to={`/players/${item.playerId}`} style={{ color: 'var(--color-primary)', textDecoration: 'none', fontWeight: 500 }}>
                          {item.name}
                        </Link>
                        <span style={{ color: 'var(--color-text-muted)', marginLeft: '6px' }}>({item.team})</span>
                      </div>
                      <strong>{item.volume.toFixed(2)} créditos</strong>
                    </div>
                    <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '12px', color: 'var(--color-text-muted)', marginTop: '4px' }}>
                      <span>{item.trades} operaciones · {item.tokensTraded} tokens</span>
                      <span>Precio actual: {item.currentPrice.toFixed(2)} cr.</span>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </>
        )}
      </div>

      {market?.generatedAt && (
        <div style={{ marginTop: 'var(--space-md)', fontSize: '11px', color: 'var(--color-text-muted)', textAlign: 'right' }}>
          Actualizado: {new Date(market.generatedAt).toLocaleString('es-AR')}
        </div>
      )}
    </div>
  );
};
