import { useEffect, useState } from 'react';
import { getPlayers } from '../api/playerService';
import type { Player } from '../types/player';
import { Pagination } from '../components/Pagination';
import { useNavigate } from 'react-router-dom';
import { PriceChange } from '../components/PriceChange';

export default function PlayersPage() {
  const [players, setPlayers] = useState<Player[]>([]);
  const [loading, setLoading] = useState(true);
  const [nameSearch, setNameSearch] = useState('');
  const [league, setLeague] = useState('');
  const [position, setPosition] = useState('');
  const [date, setDate] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const navigate = useNavigate();

  const fetchPlayers = async () => {
    try {
      setLoading(true);
      const data = await getPlayers({ name: nameSearch, league, position, date: date ? `${date}T00:00:00` : undefined, page, size: 20 });
      setPlayers(data.content);
      setTotalPages(data.totalPages);
    } catch (err) {
      console.error("Error loading players:", err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchPlayers();
  }, [nameSearch, league, position, date, page]);

  if (loading && players.length === 0) return <div>Cargando...</div>;

  return (
    <div>
      <h1>Catálogo de Jugadores</h1>
      
      <div style={{ display: 'flex', gap: '10px', marginBottom: '20px', flexWrap: 'wrap' }}>
        <input className="input-field" placeholder="Nombre..." value={nameSearch} onChange={(e) => { setNameSearch(e.target.value); setPage(0); }} />
        <select className="input-field" value={league} onChange={(e) => { setLeague(e.target.value); setPage(0); }}>
            <option value="">Todas las ligas</option>
            {['PL', 'PD', 'SA', 'BL1', 'FL1'].map(l => <option key={l} value={l}>{l}</option>)}
        </select>
        <select className="input-field" value={position} onChange={(e) => { setPosition(e.target.value); setPage(0); }}>
            <option value="">Todas las pos.</option>
            {['Goalkeeper', 'Defence', 'Midfield', 'Offence'].map(p => <option key={p} value={p}>{p}</option>)}
        </select>
        <input className="input-field" type="date" value={date} onChange={(e) => { setDate(e.target.value); setPage(0); }} />
      </div>

      <table className="table-base" style={{ width: '100%', borderCollapse: 'collapse', marginTop: '20px' }}>
        <thead>
          <tr>
            <th style={{ textAlign: 'left', padding: '8px' }}>Nombre</th>
            <th style={{ textAlign: 'left', padding: '8px' }}>Posición</th>
            <th style={{ textAlign: 'left', padding: '8px' }}>Equipo</th>
            <th style={{ textAlign: 'left', padding: '8px' }}>Liga</th>
            <th style={{ textAlign: 'left', padding: '8px' }}>Cotización</th>
            <th style={{ textAlign: 'left', padding: '8px' }}>Variación</th>
            <th style={{ textAlign: 'left', padding: '8px' }}>Acción</th>
          </tr>
        </thead>
        <tbody>
          {players.map(p => (
            <tr 
              key={p.id} 
              onClick={() => navigate(`/players/${p.id}`)}
              style={{ cursor: 'pointer' }}
            >
              <td style={{ padding: '8px' }}>{p.name}</td>
              <td style={{ padding: '8px' }}>{p.position}</td>
              <td style={{ padding: '8px' }}>{p.team}</td>
              <td style={{ padding: '8px' }}>{p.league}</td>
              <td style={{ padding: '8px' }}>{p.price ? `${p.price.toLocaleString('es-AR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} créditos` : '1,00 créditos'}</td>
              <td style={{ padding: '8px' }}>
                <PriceChange variationPercent={p.variationPercent} nullAsDash={true} />
              </td>
              <td style={{ padding: '8px' }} onClick={(e) => e.stopPropagation()}>
                <button className="btn btn-primary" style={{ padding: '4px 8px', fontSize: '13px' }} onClick={() => navigate(`/market?playerId=${p.id}`)}>Operar</button>
              </td>
            </tr>
          ))}
          {players.length === 0 && !loading && (
            <tr>
              <td colSpan={7} style={{ textAlign: 'center', padding: '20px', color: 'var(--color-text-muted)' }}>No se encontraron jugadores</td>
            </tr>
          )}
        </tbody>
      </table>
      <Pagination currentPage={page} totalPages={totalPages} onPageChange={setPage} />
    </div>
  );
}
