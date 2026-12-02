import React, { useEffect, useState } from 'react';
import { getMetrics } from '../../api/adminService';
import type { AdminMetrics, EndpointMetric, TopTradedPlayer } from '../../types/admin';

interface MetricsPanelProps {
  jobsVersion: number;
  embedded?: boolean;
}

const formatNumber = (val: number | null | undefined): string => {
  if (val === null || val === undefined) return '—';
  return val.toLocaleString('es-AR');
};

const formatCredits = (val: number | null | undefined): string => {
  if (val === null || val === undefined) return '—';
  return `${val.toLocaleString('es-AR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} créditos`;
};

const formatPercent = (val: number | null | undefined): string => {
  if (val === null || val === undefined) return '—';
  return `${val.toFixed(2)}%`;
};

const formatLatency = (val: number | null | undefined): string => {
  if (val === null || val === undefined) return '—';
  return `${val.toFixed(1)} ms`;
};

const formatDate = (val: string | null | undefined): string => {
  if (!val) return '—';
  try {
    return new Date(val).toLocaleString('es-AR');
  } catch {
    return val;
  }
};

const formatUptime = (seconds: number): string => {
  if (seconds < 0) return '0 s';
  const h = Math.floor(seconds / 3600);
  const m = Math.floor((seconds % 3600) / 60);
  const s = seconds % 60;
  const parts: string[] = [];
  if (h > 0) parts.push(`${h} h`);
  if (m > 0 || h > 0) parts.push(`${m} min`);
  parts.push(`${s} s`);
  return parts.join(' ');
};

export const MetricsPanel: React.FC<MetricsPanelProps> = ({ jobsVersion, embedded = false }) => {
  const [metrics, setMetrics] = useState<AdminMetrics | null>(null);
  const [days, setDays] = useState<number>(7);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const fetchMetrics = async () => {
    try {
      setLoading(true);
      const data = await getMetrics(days);
      setMetrics(data);
      setError(null);
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al cargar métricas');
      setError(errorText ?? 'Error al cargar métricas');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchMetrics();
  }, [days, jobsVersion]);

  return (
    <div className={embedded ? '' : "card"} style={{ marginTop: embedded ? 0 : 'var(--space-md)', marginBottom: embedded ? 0 : 'var(--space-md)' }}>
      <div style={{ display: 'flex', justifyContent: embedded ? 'flex-end' : 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '10px', marginBottom: '16px' }}>
        {!embedded && <h3>Métricas</h3>}
        <div style={{ display: 'flex', gap: '10px', alignItems: 'center' }}>
          <label style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>Período del mercado:</label>
          <select
            className="input-field"
            value={days}
            onChange={(e) => setDays(Number(e.target.value))}
            style={{ fontSize: '13px', padding: '4px 8px' }}
          >
            <option value={7}>7 días</option>
            <option value={30}>30 días</option>
            <option value={90}>90 días</option>
          </select>
          <button
            className="btn btn-primary"
            onClick={fetchMetrics}
            disabled={loading}
            style={{ fontSize: '13px', padding: '6px 12px' }}
          >
            {loading ? 'Cargando…' : 'Actualizar'}
          </button>
        </div>
      </div>

      {error && <p style={{ color: 'var(--color-negative)', marginBottom: '12px', fontSize: '13px' }}>{error}</p>}

      {metrics && (
        <div style={{ fontSize: '13px', color: 'var(--color-text-muted)', marginBottom: '20px', display: 'flex', gap: '20px', flexWrap: 'wrap' }}>
          <span>Actualizado: {formatDate(metrics.generatedAt)}</span>
          <span>App en marcha desde {formatDate(metrics.startedAt)} ({formatUptime(metrics.uptimeSeconds)})</span>
        </div>
      )}

      {metrics && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
          {/* a) Técnicas */}
          <div style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '16px', background: 'var(--color-surface)' }}>
            <h4 style={{ margin: '0 0 4px 0', fontSize: '1.1rem' }}>Métricas Técnicas</h4>
            <span style={{ fontSize: '12px', color: 'var(--color-text-muted)', display: 'block', marginBottom: '12px' }}>
              Desde el último arranque de la app
            </span>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: '12px', marginBottom: '16px' }}>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Requests Totales</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold' }}>{formatNumber(metrics.technical.totalRequests)}</div>
              </div>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Errores 4xx (Cliente)</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold', color: 'var(--color-negative)' }}>
                  {formatNumber(metrics.technical.clientErrors)} <span style={{ fontSize: '12px', fontWeight: 'normal' }}>({formatPercent(metrics.technical.clientErrorRate)})</span>
                </div>
              </div>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Errores 5xx (Servidor)</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold', color: 'var(--color-negative)' }}>
                  {formatNumber(metrics.technical.serverErrors)} <span style={{ fontSize: '12px', fontWeight: 'normal' }}>({formatPercent(metrics.technical.serverErrorRate)})</span>
                </div>
              </div>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Latencia Promedio</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold' }}>{formatLatency(metrics.technical.avgLatencyMs)}</div>
              </div>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Latencia p95</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold' }}>{formatLatency(metrics.technical.p95LatencyMs)}</div>
              </div>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Latencia Máxima</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold' }}>
                  {formatLatency(metrics.technical.maxLatencyMs)}{' '}
                  <span style={{ fontSize: '11px', fontWeight: 'normal', color: 'var(--color-text-muted)' }}>máximo reciente</span>
                </div>
              </div>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', gap: '16px' }}>
              <div>
                <h5 style={{ margin: '0 0 8px 0', fontSize: '1rem' }}>Endpoints más lentos</h5>
                {metrics.technical.slowestEndpoints.length === 0 ? (
                  <p style={{ color: 'var(--color-text-muted)', fontStyle: 'italic', fontSize: '13px' }}>Sin datos todavía</p>
                ) : (
                  <div style={{ overflowX: 'auto' }}>
                    <table className="table-base" style={{ fontSize: '12px' }}>
                      <thead>
                        <tr>
                          <th>Método / URI</th>
                          <th className="numeric">Reqs</th>
                          <th className="numeric">Prom</th>
                          <th className="numeric">p95</th>
                        </tr>
                      </thead>
                      <tbody>
                        {metrics.technical.slowestEndpoints.map((ep: EndpointMetric, i: number) => (
                          <tr key={i}>
                            <td><code>{ep.method} {ep.uri}</code></td>
                            <td className="numeric">{formatNumber(ep.requests)}</td>
                            <td className="numeric">{formatLatency(ep.avgLatencyMs)}</td>
                            <td className="numeric">{formatLatency(ep.p95LatencyMs)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>

              <div>
                <h5 style={{ margin: '0 0 8px 0', fontSize: '1rem' }}>Endpoints con más errores</h5>
                {metrics.technical.topErrorEndpoints.length === 0 ? (
                  <p style={{ color: 'var(--color-text-muted)', fontStyle: 'italic', fontSize: '13px' }}>Sin datos todavía</p>
                ) : (
                  <div style={{ overflowX: 'auto' }}>
                    <table className="table-base" style={{ fontSize: '12px' }}>
                      <thead>
                        <tr>
                          <th>Método / URI</th>
                          <th className="numeric">Reqs</th>
                          <th className="numeric">Err</th>
                          <th className="numeric">% Err</th>
                        </tr>
                      </thead>
                      <tbody>
                        {metrics.technical.topErrorEndpoints.map((ep: EndpointMetric, i: number) => (
                          <tr key={i}>
                            <td><code>{ep.method} {ep.uri}</code></td>
                            <td className="numeric">{formatNumber(ep.requests)}</td>
                            <td className="numeric">{formatNumber(ep.errors)}</td>
                            <td className="numeric">{formatPercent(ep.errorRate)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </div>
          </div>

          {/* b) Usuarios & c) Mercado & d) Tokens & e) Cotizaciones Grid */}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', gap: '16px' }}>
            {/* b) Usuarios */}
            <div style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '16px', background: 'var(--color-surface)' }}>
              <h4 style={{ margin: '0 0 12px 0', fontSize: '1.1rem' }}>Usuarios</h4>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Registrados:</span>
                  <strong>{formatNumber(metrics.business.users.registeredUsers)}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Con posiciones:</span>
                  <strong>{formatNumber(metrics.business.users.usersWithPositions)}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Depósitos (cant):</span>
                  <strong>{formatNumber(metrics.business.users.depositsCount)}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Depósitos (total):</span>
                  <strong>{formatCredits(metrics.business.users.depositsTotal)}</strong>
                </div>
              </div>
            </div>

            {/* d) Tokens */}
            <div style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '16px', background: 'var(--color-surface)' }}>
              <h4 style={{ margin: '0 0 12px 0', fontSize: '1.1rem' }}>Tokens</h4>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '8px', marginBottom: '12px' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Jugadores:</span>
                  <strong>{formatNumber(metrics.business.tokens.players)}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Tokens emitidos:</span>
                  <strong>{formatNumber(metrics.business.tokens.tokensIssued)}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Tokens superusuario:</span>
                  <strong>{formatNumber(metrics.business.tokens.tokensSuperuser)}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Tokens usuarios:</span>
                  <strong>{formatNumber(metrics.business.tokens.tokensUsers)}</strong>
                </div>
              </div>
              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '12px', marginBottom: '4px' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Participación de usuarios:</span>
                  <strong>{formatPercent(metrics.business.tokens.usersSharePercent)}</strong>
                </div>
                <div style={{ width: '100%', height: '8px', background: 'var(--color-border)', borderRadius: '4px', overflow: 'hidden' }}>
                  <div
                    style={{
                      width: `${Math.min(100, Math.max(0, metrics.business.tokens.usersSharePercent))}%`,
                      height: '100%',
                      background: 'var(--color-primary)',
                      borderRadius: '4px'
                    }}
                  />
                </div>
              </div>
            </div>

            {/* e) Cotizaciones */}
            <div style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '16px', background: 'var(--color-surface)' }}>
              <h4 style={{ margin: '0 0 12px 0', fontSize: '1.1rem' }}>Cotizaciones</h4>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Estrategia activa:</span>
                  <strong>
                    {metrics.business.quotes.activeStrategyCode
                      ? `${metrics.business.quotes.activeStrategyCode} v${metrics.business.quotes.activeStrategyVersion}`
                      : 'Sin estrategia activa'}
                  </strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Último recálculo:</span>
                  <strong>{metrics.business.quotes.lastCalculatedAt ? formatDate(metrics.business.quotes.lastCalculatedAt) : 'Nunca'}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Cotizaciones totales:</span>
                  <strong>{formatNumber(metrics.business.quotes.quotesTotal)}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Jugadores cotizados:</span>
                  <strong style={{ color: 'var(--color-positive)' }}>{formatNumber(metrics.business.quotes.playersQuoted)}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--color-text-muted)' }}>Sin cotización:</span>
                  <strong style={{ color: 'var(--color-negative)' }}>{formatNumber(metrics.business.quotes.playersWithoutQuote)}</strong>
                </div>
              </div>
            </div>
          </div>

          {/* c) Mercado */}
          <div style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '16px', background: 'var(--color-surface)' }}>
            <h4 style={{ margin: '0 0 12px 0', fontSize: '1.1rem' }}>Mercado (últimos {metrics.business.market.periodDays} días)</h4>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: '12px', marginBottom: '16px' }}>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Operaciones Totales</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold' }}>{formatNumber(metrics.business.market.tradesTotal)}</div>
              </div>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Volumen Total</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold' }}>{formatCredits(metrics.business.market.volumeTotal)}</div>
              </div>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Operaciones ({metrics.business.market.periodDays}d)</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold' }}>{formatNumber(metrics.business.market.tradesInPeriod)}</div>
              </div>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Volumen ({metrics.business.market.periodDays}d)</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold' }}>{formatCredits(metrics.business.market.volumeInPeriod)}</div>
              </div>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Órdenes Compra Abiertas</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold' }}>{formatNumber(metrics.business.market.openBuyOrders)}</div>
              </div>
              <div style={{ background: 'var(--color-bg)', padding: '10px', borderRadius: 'var(--radius-sm)' }}>
                <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Órdenes Venta Abiertas</div>
                <div style={{ fontSize: '18px', fontWeight: 'bold' }}>{formatNumber(metrics.business.market.openSellOrders)}</div>
              </div>
            </div>

            <h5 style={{ margin: '16px 0 8px 0', fontSize: '1rem' }}>Jugadores más operados</h5>
            {metrics.business.market.topTradedPlayers.length === 0 ? (
              <p style={{ color: 'var(--color-text-muted)', fontStyle: 'italic', fontSize: '13px' }}>Sin datos todavía</p>
            ) : (
              <div style={{ overflowX: 'auto' }}>
                <table className="table-base" style={{ fontSize: '12px' }}>
                  <thead>
                    <tr>
                      <th>Jugador</th>
                      <th>Equipo</th>
                      <th className="numeric">Operaciones</th>
                      <th className="numeric">Tokens Operados</th>
                      <th className="numeric">Volumen</th>
                    </tr>
                  </thead>
                  <tbody>
                    {metrics.business.market.topTradedPlayers.map((p: TopTradedPlayer) => (
                      <tr key={p.playerId}>
                        <td><strong>{p.name}</strong></td>
                        <td>{p.team}</td>
                        <td className="numeric">{formatNumber(p.trades)}</td>
                        <td className="numeric">{formatNumber(p.tokensTraded)}</td>
                        <td className="numeric">{formatCredits(p.volume)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Caché */}
          {metrics.caches && metrics.caches.length > 0 && (
            <div style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '16px', background: 'var(--color-surface)' }}>
              <h4 style={{ margin: '0 0 12px 0', fontSize: '1.1rem' }}>Caché</h4>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', gap: '16px' }}>
                {metrics.caches.map((cache, idx) => {
                  const cacheNamesMap: Record<string, string> = {
                    rankingSnapshot: 'Ranking',
                    weeklyTrends: 'Tendencias',
                    marketMovers: 'Mercado'
                  };
                  const displayName = cacheNamesMap[cache.name] || cache.name;
                  return (
                    <div key={idx} style={{ background: 'var(--color-bg)', padding: '12px', borderRadius: 'var(--radius-sm)', border: '1px solid var(--color-border)' }}>
                      <div style={{ fontWeight: 'bold', fontSize: '1rem', marginBottom: '8px', color: 'var(--color-primary)' }}>{displayName}</div>
                      <div style={{ display: 'flex', flexDirection: 'column', gap: '6px', fontSize: '13px' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                          <span style={{ color: 'var(--color-text-muted)' }}>% Aciertos:</span>
                          <strong>{formatPercent(cache.hitRatePercent)}</strong>
                        </div>
                        <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                          <span style={{ color: 'var(--color-text-muted)' }}>Aciertos / Fallos:</span>
                          <strong>{formatNumber(cache.hits)} / {formatNumber(cache.misses)}</strong>
                        </div>
                        <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                          <span style={{ color: 'var(--color-text-muted)' }}>Desalojos (evictions):</span>
                          <strong>{formatNumber(cache.evictions)}</strong>
                        </div>
                        <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                          <span style={{ color: 'var(--color-text-muted)' }}>Tamaño (size):</span>
                          <strong>{formatNumber(cache.size)}</strong>
                        </div>
                        {cache.snapshotBuiltAt && (
                          <div style={{ display: 'flex', justifyContent: 'space-between', borderTop: '1px solid var(--color-border)', paddingTop: '6px', marginTop: '4px' }}>
                            <span style={{ color: 'var(--color-text-muted)' }}>Snapshot armado:</span>
                            <strong>{formatDate(cache.snapshotBuiltAt)}</strong>
                          </div>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
};
