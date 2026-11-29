import { useEffect, useState } from 'react';
import { getPortfolio } from '../api/userService';
import type { Portfolio } from '../api/userService';
import { useNavigate } from 'react-router-dom';

const COLORS = ['#3b82f6', '#16a34a', '#a855f7', '#f59e0b', '#ec4899', '#06b6d4', '#84cc16', '#6366f1'];

export default function PortfolioPage() {
  const navigate = useNavigate();
  const [portfolio, setPortfolio] = useState<Portfolio | null>(null);
  const [loading, setLoading] = useState(true);
  const [hoveredSlice, setHoveredSlice] = useState<any | null>(null);

  useEffect(() => {
    async function loadData() {
      try {
        const p = await getPortfolio();
        setPortfolio(p);
      } catch (err) {
        console.error("Error loading portfolio:", err);
      } finally {
        setLoading(false);
      }
    }
    loadData();
  }, []);

  if (loading) return <div>Cargando portfolio...</div>;

  const positions = portfolio?.posiciones ? portfolio.posiciones.filter(p => p.cantidad > 0) : [];
  const totalPortfolioValue = positions.reduce((sum, p) => sum + (p.valorTotal || 0), 0);

  let cumulativePercent = 0;
  const slices = positions.map((pos: any, index: number) => {
    const value = pos.valorTotal || 0;
    const percentage = totalPortfolioValue > 0 ? (value / totalPortfolioValue) * 100 : 0;
    const radius = 38;
    const circumference = 2 * Math.PI * radius;
    const strokeLength = (percentage / 100) * circumference;
    const strokeDasharray = `${strokeLength} ${circumference - strokeLength}`;
    const strokeDashoffset = -((cumulativePercent / 100) * circumference);
    cumulativePercent += percentage;

    return {
      ...pos,
      percentage,
      color: COLORS[index % COLORS.length],
      strokeDasharray,
      strokeDashoffset
    };
  });

  return (
    <div>
      <h1>Mi Portfolio</h1>
      {positions.length === 0 ? (
        <p>No tienes posiciones abiertas actualmente.</p>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'minmax(0, 4fr) minmax(0, 1fr)', gap: '20px', alignItems: 'start' }}>
          {/* Left Column (~80%) */}
          <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', backgroundColor: 'var(--color-surface)', borderRadius: 'var(--radius-sm)', boxShadow: 'var(--shadow-sm)' }}>
              <thead>
                <tr style={{ borderBottom: '1px solid var(--color-border)', backgroundColor: '#f1f5f9' }}>
                  <th style={{ textAlign: 'left', padding: '10px' }}>Jugador</th>
                  <th style={{ textAlign: 'left', padding: '10px' }}>Cantidad</th>
                  <th style={{ textAlign: 'left', padding: '10px' }}>Precio Prom.</th>
                  <th style={{ textAlign: 'left', padding: '10px' }}>Precio Actual</th>
                  <th style={{ textAlign: 'left', padding: '10px' }}>Valor Total</th>
                  <th style={{ textAlign: 'left', padding: '10px' }}>Ganancia/Pérdida</th>
                  <th style={{ textAlign: 'left', padding: '10px' }}>Acción</th>
                </tr>
              </thead>
              <tbody>
                {positions.map((pos: any) => {
                  const color = pos.porcentajeGanancia > 0 ? 'green' : pos.porcentajeGanancia < 0 ? 'red' : 'inherit';
                  return (
                    <tr key={pos.playerId} style={{ borderBottom: '1px solid var(--color-border)' }}>
                      <td style={{ padding: '10px', fontWeight: '500' }}>{pos.playerName}</td>
                      <td style={{ padding: '10px' }}>{pos.cantidad}</td>
                      <td style={{ padding: '10px' }}>${pos.precioPromedio.toFixed(2)}</td>
                      <td style={{ padding: '10px' }}>${pos.precioActual.toFixed(2)}</td>
                      <td style={{ padding: '10px' }}>${pos.valorTotal.toFixed(2)}</td>
                      <td style={{ padding: '10px', color, fontWeight: '500' }}>{pos.porcentajeGanancia.toFixed(2)}%</td>
                      <td style={{ padding: '10px' }}>
                          <button className="btn btn-primary" style={{ padding: '4px 10px', fontSize: '0.85rem' }} onClick={() => navigate(`/market?playerId=${pos.playerId}`)}>Operar</button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
            
            <div style={{ textAlign: 'right', padding: '12px 16px', backgroundColor: 'var(--color-surface)', borderRadius: 'var(--radius-md)', boxShadow: 'var(--shadow-sm)', border: '1px solid var(--color-border)', display: 'flex', justifyContent: 'flex-end', gap: '24px' }}>
              <span><strong>Saldo Disponible:</strong> {portfolio?.saldoDisponible} créditos</span>
              <span><strong>Total Invertido:</strong> {portfolio?.totalInvertido} créditos</span>
            </div>
          </div>

          {/* Right Column (~20%) - Pie Chart & Legend */}
          <div className="card" style={{ padding: '14px', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: '12px' }}>
            <h3 style={{ margin: '0 0 5px 0', fontSize: '1rem', borderBottom: 'none', textAlign: 'center' }}>Distribución</h3>
            
            <div style={{ position: 'relative', width: '100px', height: '100px', display: 'flex', justifyContent: 'center', alignItems: 'center' }}>
              <svg width="100" height="100" viewBox="0 0 100 100" style={{ transform: 'rotate(-90deg)' }}>
                <circle cx="50" cy="50" r="38" fill="transparent" stroke="#e2e8f0" strokeWidth="22" />
                {slices.map((slice, i) => (
                  <circle
                    key={i}
                    cx="50"
                    cy="50"
                    r="38"
                    fill="transparent"
                    stroke={slice.color}
                    strokeWidth="22"
                    strokeDasharray={slice.strokeDasharray}
                    strokeDashoffset={slice.strokeDashoffset}
                    onMouseEnter={() => setHoveredSlice(slice)}
                    onMouseLeave={() => setHoveredSlice(null)}
                    style={{ cursor: 'pointer' }}
                  />
                ))}
              </svg>
            </div>

            {/* Hover Tooltip Info Box */}
            <div style={{ minHeight: '60px', width: '100%', fontSize: '0.8rem', textAlign: 'center', padding: '6px', backgroundColor: '#f8fafc', borderRadius: '4px', border: '1px solid var(--color-border)' }}>
              {hoveredSlice ? (
                <div>
                  <strong>{hoveredSlice.playerName}</strong><br/>
                  Invertido: ${hoveredSlice.valorTotal.toFixed(2)}<br/>
                  Tokens: {hoveredSlice.cantidad}<br/>
                  Portafolio: {hoveredSlice.percentage.toFixed(1)}%
                </div>
              ) : (
                <span style={{ color: 'var(--color-text-muted)' }}>Pasa el cursor sobre la torta</span>
              )}
            </div>

            <div style={{ width: '100%' }}>
              <div style={{ fontWeight: '600', fontSize: '0.85rem', marginBottom: '6px', textAlign: 'center' }}>Mis tenencias</div>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.8rem', fontWeight: 'bold', borderBottom: '1px solid var(--color-border)', paddingBottom: '4px', marginBottom: '6px' }}>
                <span>Activo</span>
                <span>Portafolio %</span>
              </div>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '4px', maxHeight: '150px', overflowY: 'auto' }}>
                {slices.map((slice, i) => (
                  <div 
                    key={i} 
                    onMouseEnter={() => setHoveredSlice(slice)}
                    onMouseLeave={() => setHoveredSlice(null)}
                    style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: '0.8rem', cursor: 'pointer', padding: '2px 4px', borderRadius: '3px', backgroundColor: hoveredSlice?.playerId === slice.playerId ? '#e2e8f0' : 'transparent' }}
                  >
                    <span style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                      <span style={{ width: '8px', height: '8px', borderRadius: '50%', backgroundColor: slice.color }}></span>
                      <strong style={{ fontSize: '0.75rem' }}>{slice.playerName}</strong>
                    </span>
                    <span>{slice.percentage.toFixed(1)}%</span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
