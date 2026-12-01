import React, { useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { getPlayerDetail, getPlayerQuotes, getPlayerStats } from '../api/playerService';
import type { Player, PlayerQuote, PlayerStats } from '../types/player';
import { PriceChange } from '../components/PriceChange';
import { QuoteChart } from '../components/QuoteChart';

export default function PlayerDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();

  const [player, setPlayer] = useState<Player | null>(null);
  const [quotes, setQuotes] = useState<PlayerQuote[]>([]);
  const [stats, setStats] = useState<PlayerStats[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Date filter states
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');

  // Selected stats index (if multiple)
  const [selectedStatIndex, setSelectedStatIndex] = useState(0);

  const playerId = Number(id);

  const loadData = async (from?: string, to?: string) => {
    if (isNaN(playerId)) {
      setError('ID de jugador inválido');
      setLoading(false);
      return;
    }
    try {
      setLoading(true);
      setError(null);
      const fromParam = from ? `${from}T00:00:00` : undefined;
      const toParam = to ? `${to}T23:59:59` : undefined;

      const [playerData, quotesData, statsData] = await Promise.all([
        getPlayerDetail(playerId),
        getPlayerQuotes(playerId, fromParam, toParam),
        getPlayerStats(playerId)
      ]);
      setPlayer(playerData);
      setQuotes(quotesData);
      setStats(statsData);
    } catch (err: any) {
      const status = err.response?.status;
      if (status === 404) {
        setError('Jugador no encontrado');
      } else {
        const msg = err.response?.data?.message || err.response?.data || 'Error al cargar los datos del jugador';
        setError(typeof msg === 'string' ? msg : 'Error al cargar los datos del jugador');
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [playerId]);

  const handleApplyFilter = (e: React.FormEvent) => {
    e.preventDefault();
    loadData(fromDate, toDate);
  };

  const handleClearFilter = () => {
    setFromDate('');
    setToDate('');
    loadData();
  };

  if (loading) {
    return <div style={{ padding: 'var(--space-lg)' }}>Cargando…</div>;
  }

  if (error || !player) {
    return (
      <div style={{ padding: 'var(--space-lg)' }}>
        <h2 style={{ color: 'var(--color-negative)' }}>{error || 'Jugador no encontrado'}</h2>
        <Link to="/players" className="btn btn-primary" style={{ display: 'inline-block', marginTop: '16px', textDecoration: 'none' }}>
          Volver al catálogo
        </Link>
      </div>
    );
  }

  // Header calculations
  const lastQuote = quotes.length > 0 ? quotes[quotes.length - 1] : null;
  const currentPrice = lastQuote ? lastQuote.price : (player.price ?? 1);
  
  // Calculate variation between last two quotes
  let headerVariation: number | null = null;
  if (quotes.length >= 2) {
    const qLast = quotes[quotes.length - 1];
    const qPrev = quotes[quotes.length - 2];
    if (qPrev.price > 0) {
      headerVariation = ((qLast.price - qPrev.price) / qPrev.price) * 100;
    }
  }

  // Compute variations for history table (reversed order: newest to oldest)
  // quotes is ascending [Q1, Q2, Q3]. We want to display descending [Q3, Q2, Q1].
  // For Q3, previous in time is Q2.
  const quotesWithVariation = quotes.map((q, idx, arr) => {
    let varPercent: number | null = null;
    if (idx > 0) {
      const prevQ = arr[idx - 1];
      if (prevQ.price > 0) {
        varPercent = ((q.price - prevQ.price) / prevQ.price) * 100;
      }
    }
    return { ...q, varPercent };
  }).reverse();

  const currentStat = stats.length > 0 ? stats[selectedStatIndex] || stats[0] : null;

  const fmtNum = (val: number | null | undefined, decimals: number = 0) => {
    if (val === null || val === undefined) return '—';
    return val.toLocaleString('es-AR', { minimumFractionDigits: decimals, maximumFractionDigits: decimals });
  };

  return (
    <div style={{ padding: 'var(--space-lg)', maxWidth: '1200px', margin: '0 auto' }}>
      {/* a) Navegación */}
      <div style={{ marginBottom: '20px' }}>
        <button
          onClick={() => {
            if (window.history.length > 2) {
              navigate(-1);
            } else {
              navigate('/players');
            }
          }}
          className="btn"
          style={{ background: 'transparent', border: '1px solid var(--color-border)', cursor: 'pointer' }}
        >
          ← Volver al catálogo
        </button>
      </div>

      {/* b) Encabezado */}
      <div className="card" style={{ marginBottom: '24px', display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '20px' }}>
        <div>
          <h1 style={{ margin: '0 0 8px 0', borderBottom: 'none', paddingBottom: 0 }}>{player.name}</h1>
          <div style={{ color: 'var(--color-text-muted)', fontSize: '14px', display: 'flex', gap: '12px', flexWrap: 'wrap', marginBottom: '8px' }}>
            <span>Equipo: <strong>{player.team || '—'}</strong></span>
            <span>Liga: <strong>{player.league || '—'}</strong></span>
            <span>Posición: <strong>{player.position || '—'}</strong></span>
            <span>Nacionalidad: <strong>{player.nationality || '—'}</strong></span>
          </div>

          <div style={{ display: 'flex', alignItems: 'baseline', gap: '12px', marginTop: '12px' }}>
            <span style={{ fontSize: '24px', fontWeight: 'bold' }}>
              {currentPrice.toLocaleString('es-AR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} créditos
              {!lastQuote && <span style={{ fontSize: '12px', fontWeight: 'normal', color: 'var(--color-text-muted)' }}> (sin cotización)</span>}
            </span>
            <PriceChange variationPercent={headerVariation} nullAsDash={false} />
          </div>

          {lastQuote && (
            <div style={{ fontSize: '12px', color: 'var(--color-text-muted)', marginTop: '4px' }}>
              Estrategia: <code>{lastQuote.strategyCode} v{lastQuote.strategyVersion}</code> · {new Date(lastQuote.calculatedAt).toLocaleDateString('es-AR')}
            </div>
          )}
        </div>

        <div>
          <button
            className="btn btn-primary"
            onClick={() => navigate(`/market?playerId=${player.id}`)}
            style={{ fontSize: '15px', padding: '10px 20px' }}
          >
            Operar
          </button>
        </div>
      </div>

      {/* c) Evolución de la cotización */}
      <div className="card" style={{ marginBottom: '24px' }}>
        <h3 style={{ marginTop: 0 }}>Evolución de la Cotización</h3>

        <form onSubmit={handleApplyFilter} style={{ display: 'flex', gap: '10px', alignItems: 'center', marginBottom: '16px', flexWrap: 'wrap' }}>
          <label style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>Desde:</label>
          <input
            type="date"
            className="input-field"
            value={fromDate}
            onChange={(e) => setFromDate(e.target.value)}
          />
          <label style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>Hasta:</label>
          <input
            type="date"
            className="input-field"
            value={toDate}
            onChange={(e) => setToDate(e.target.value)}
          />
          <button type="submit" className="btn btn-primary" style={{ fontSize: '13px', padding: '6px 12px' }}>Aplicar</button>
          <button type="button" onClick={handleClearFilter} className="btn" style={{ fontSize: '13px', padding: '6px 12px', border: '1px solid var(--color-border)', background: 'transparent' }}>Limpiar</button>
        </form>

        <QuoteChart quotes={quotes} />

        <h4 style={{ margin: '24px 0 12px 0', fontSize: '1.1rem' }}>Historial de Cotizaciones</h4>
        <div style={{ overflowX: 'auto', maxHeight: '300px', overflowY: 'auto' }}>
          <table className="table-base" style={{ fontSize: '13px', width: '100%' }}>
            <thead>
              <tr>
                <th style={{ width: '20%' }}>Fecha</th>
                <th className="numeric" style={{ width: '20%' }}>Precio</th>
                <th className="numeric" style={{ width: '25%', paddingRight: '40px' }}>Variación</th>
                <th style={{ width: '35%', paddingLeft: '35px' }}>Estrategia</th>
              </tr>
            </thead>
            <tbody>
              {quotesWithVariation.map((q, idx) => (
                <tr key={idx}>
                  <td>{new Date(q.calculatedAt).toLocaleDateString('es-AR')}</td>
                  <td className="numeric"><strong>${q.price.toFixed(2)}</strong></td>
                  <td className="numeric" style={{ paddingRight: '40px' }}>
                    <PriceChange variationPercent={q.varPercent} nullAsDash={true} />
                  </td>
                  <td style={{ paddingLeft: '35px' }}><code>{q.strategyCode} v{q.strategyVersion}</code></td>
                </tr>
              ))}
              {quotesWithVariation.length === 0 && (
                <tr>
                  <td colSpan={4} style={{ textAlign: 'center', color: 'var(--color-text-muted)', padding: '16px' }}>Sin registros en el historial</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* d) Estadísticas (WhoScored) */}
      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '10px', marginBottom: '16px' }}>
          <h3 style={{ margin: 0 }}>Estadísticas (WhoScored)</h3>

          {stats.length > 1 && (
            <select
              className="input-field"
              value={selectedStatIndex}
              onChange={(e) => setSelectedStatIndex(Number(e.target.value))}
              style={{ fontSize: '13px' }}
            >
              {stats.map((st, idx) => (
                <option key={idx} value={idx}>
                  {st.seasonName || '—'} · {st.teamName || '—'} · {st.tournamentName || '—'}
                </option>
              ))}
            </select>
          )}
        </div>

        {stats.length === 0 ? (
          <p style={{ color: 'var(--color-text-muted)', fontStyle: 'italic' }}>Sin estadísticas de WhoScored para este jugador.</p>
        ) : currentStat && (
          <div>
            {stats.length === 1 && (
              <div style={{ fontSize: '13px', color: 'var(--color-text-muted)', marginBottom: '16px' }}>
                {currentStat.seasonName || '—'} · {currentStat.teamName || '—'} · {currentStat.tournamentName || '—'}
              </div>
            )}

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', gap: '16px', marginBottom: '20px' }}>
              {/* 1. Resumen */}
              <div style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '14px', background: 'var(--color-surface)' }}>
                <h4 style={{ margin: '0 0 10px 0', fontSize: '1rem', color: 'var(--color-primary)' }}>Resumen</h4>
                <div style={{ display: 'flex', flexDirection: 'column', gap: '6px', fontSize: '13px' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Partidos:</span>
                    <strong>{fmtNum(currentStat.apps)} {currentStat.subOn ? `(${currentStat.subOn})` : ''}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Minutos jugados:</span>
                    <strong>{fmtNum(currentStat.minsPlayed)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Rating:</span>
                    <strong>{fmtNum(currentStat.rating, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Goles:</span>
                    <strong>{fmtNum(currentStat.goals)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Asistencias:</span>
                    <strong>{fmtNum(currentStat.assists)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Figura del partido:</span>
                    <strong>{fmtNum(currentStat.manOfTheMatch)}</strong>
                  </div>
                </div>
              </div>

              {/* 2. Ataque */}
              <div style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '14px', background: 'var(--color-surface)' }}>
                <h4 style={{ margin: '0 0 10px 0', fontSize: '1rem', color: 'var(--color-primary)' }}>Ataque</h4>
                <div style={{ display: 'flex', flexDirection: 'column', gap: '6px', fontSize: '13px' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Tiros por partido:</span>
                    <strong>{fmtNum(currentStat.shotsPerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Regates ganados / p.:</span>
                    <strong>{fmtNum(currentStat.dribbleWonPerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Pases clave / p.:</span>
                    <strong>{fmtNum(currentStat.keyPassPerGame, 2)}</strong>
                  </div>
                </div>
              </div>

              {/* 3. Pase */}
              <div style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '14px', background: 'var(--color-surface)' }}>
                <h4 style={{ margin: '0 0 10px 0', fontSize: '1rem', color: 'var(--color-primary)' }}>Pase</h4>
                <div style={{ display: 'flex', flexDirection: 'column', gap: '6px', fontSize: '13px' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Pases por partido:</span>
                    <strong>{fmtNum(currentStat.totalPassesPerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>% Acierto pases:</span>
                    <strong>{currentStat.passSuccess !== null ? `${currentStat.passSuccess.toFixed(2)}%` : '—'}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Centros precisos / p.:</span>
                    <strong>{fmtNum(currentStat.accurateCrossesPerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Pelotas largas precisas / p.:</span>
                    <strong>{fmtNum(currentStat.accurateLongPassPerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Pases filtrados precisos / p.:</span>
                    <strong>{fmtNum(currentStat.accurateThroughBallPerGame, 2)}</strong>
                  </div>
                </div>
              </div>

              {/* 4. Defensa */}
              <div style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '14px', background: 'var(--color-surface)' }}>
                <h4 style={{ margin: '0 0 10px 0', fontSize: '1rem', color: 'var(--color-primary)' }}>Defensa</h4>
                <div style={{ display: 'flex', flexDirection: 'column', gap: '6px', fontSize: '13px' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Entradas por partido:</span>
                    <strong>{fmtNum(currentStat.tacklePerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Intercepciones / p.:</span>
                    <strong>{fmtNum(currentStat.interceptionPerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Despejes / p.:</span>
                    <strong>{fmtNum(currentStat.clearancePerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Duelos aéreos ganados / p.:</span>
                    <strong>{fmtNum(currentStat.aerialWonPerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Bloqueos / p.:</span>
                    <strong>{fmtNum(currentStat.outfielderBlockPerGame, 2)}</strong>
                  </div>
                </div>
              </div>

              {/* 5. Disciplina y pérdidas */}
              <div style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '14px', background: 'var(--color-surface)' }}>
                <h4 style={{ margin: '0 0 10px 0', fontSize: '1rem', color: 'var(--color-primary)' }}>Disciplina y Pérdidas</h4>
                <div style={{ display: 'flex', flexDirection: 'column', gap: '6px', fontSize: '13px' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Tarjetas amarillas:</span>
                    <strong>{fmtNum(currentStat.yellowCards)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Tarjetas rojas:</span>
                    <strong>{fmtNum(currentStat.redCards)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Faltas cometidas / p.:</span>
                    <strong>{fmtNum(currentStat.foulsPerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Faltas recibidas / p.:</span>
                    <strong>{fmtNum(currentStat.foulGivenPerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Pérdidas / p. (dispossessed):</span>
                    <strong>{fmtNum(currentStat.dispossessedPerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Balones perdidos / p. (turnover):</span>
                    <strong>{fmtNum(currentStat.turnoverPerGame, 2)}</strong>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--color-text-muted)' }}>Veces regateado / p.:</span>
                    <strong>{fmtNum(currentStat.wasDribbledPerGame, 2)}</strong>
                  </div>
                </div>
              </div>
            </div>

            <div style={{ fontSize: '12px', color: 'var(--color-text-muted)', display: 'flex', gap: '16px', flexWrap: 'wrap', borderTop: '1px solid var(--color-border)', paddingTop: '12px' }}>
              <span>Edad: <strong>{fmtNum(currentStat.age)}</strong></span>
              <span>Altura: <strong>{currentStat.height ? `${currentStat.height} cm` : '—'}</strong></span>
              <span>Peso: <strong>{currentStat.weight ? `${currentStat.weight} kg` : '—'}</strong></span>
              <span>Datos actualizados: <strong>{currentStat.updatedAt ? new Date(currentStat.updatedAt).toLocaleString('es-AR') : '—'}</strong></span>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
