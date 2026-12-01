import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getRanking } from '../../api/playerService';
import type { RankingItem } from '../../types/player';
import { PriceChange } from '../PriceChange';

export const TopRankingCard: React.FC = () => {
  const [ranking, setRanking] = useState<RankingItem[] | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    getRanking(0, 5)
      .then((res) => {
        setRanking(res.content);
        setLoading(false);
      })
      .catch((err) => {
        const msg = err.response?.data?.message ?? err.response?.data ?? 'Error al cargar el ranking';
        setError(typeof msg === 'string' ? msg : 'Error al cargar el ranking');
        setLoading(false);
      });
  }, []);

  return (
    <div className="card" style={{ display: 'flex', flexDirection: 'column', justifyContent: 'space-between', height: '100%', boxSizing: 'border-box' }}>
      <div>
        <h3 style={{ marginTop: 0 }}>Top 5 del ranking</h3>
        {loading && <p style={{ color: 'var(--color-text-muted)' }}>Cargando…</p>}
        {error && <p style={{ color: 'var(--color-negative)', fontSize: '13px' }}>{error}</p>}
        {!loading && !error && ranking && ranking.length === 0 && (
          <p style={{ color: 'var(--color-text-muted)', fontStyle: 'italic' }}>Todavía no hay jugadores cotizados.</p>
        )}
        {!loading && !error && ranking && ranking.length > 0 && (
          <div style={{ overflowX: 'auto' }}>
            <table className="table-base" style={{ fontSize: '13px' }}>
              <thead>
                <tr>
                  <th>#</th>
                  <th>Jugador</th>
                  <th>Equipo</th>
                  <th className="numeric">Precio</th>
                  <th className="numeric">Var.</th>
                </tr>
              </thead>
              <tbody>
                {ranking.map((item) => (
                  <tr key={item.playerId}>
                    <td>{item.rank}</td>
                    <td>
                      <Link to={`/players/${item.playerId}`} style={{ color: 'var(--color-primary)', textDecoration: 'none', fontWeight: 500 }}>
                        {item.name}
                      </Link>
                    </td>
                    <td>{item.team}</td>
                    <td className="numeric">{item.price.toFixed(2)} cr.</td>
                    <td className="numeric">
                      <PriceChange variationPercent={item.variationPercent} nullAsDash />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
      <div style={{ marginTop: 'var(--space-md)', textAlign: 'right' }}>
        <Link to="/players" style={{ color: 'var(--color-primary)', textDecoration: 'none', fontWeight: 500, fontSize: '13px' }}>
          Ver catálogo completo →
        </Link>
      </div>
    </div>
  );
};
