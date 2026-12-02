import { useState, useEffect, useRef } from 'react';
import { getPlayers, getPlayerDetail } from '../api/playerService';
import { createOrder } from '../api/orderService';
import { getPrice, getOrderBook, getLastTrade } from '../api/marketService';
import { getPortfolio } from '../api/userService';
import type { Portfolio } from '../api/userService';
import type { Player } from '../types/player';
import type { OrderBook } from '../api/marketService';
import { Pagination } from '../components/Pagination';
import { NumberInput } from '../components/NumberInput';
import { useSearchParams } from 'react-router-dom';
import { getErrorMessage } from '../utils/errorHandler';

export default function MarketPage() {
  const [searchParams] = useSearchParams();
  const [players, setPlayers] = useState<Player[]>([]);
  const initialPlayerId = searchParams.get('playerId') ? Number(searchParams.get('playerId')) : '';
  const [playerId, setPlayerId] = useState<number | ''>(initialPlayerId);
  const [price, setPrice] = useState<number | null>(null);
  const [lastTrade, setLastTrade] = useState<number | null>(null);
  const [orderBook, setOrderBook] = useState<OrderBook | null>(null);
  const [portfolio, setPortfolio] = useState<Portfolio | null>(null);
  
  const [orderSide, setOrderSide] = useState<'BUY' | 'SELL'>('BUY');
  const [orderType, setOrderType] = useState<'MARKET' | 'LIMIT'>('MARKET');
  const [limitPrice, setLimitPrice] = useState<number | ''>('');
  const [quantity, setQuantity] = useState<number>(1);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<{ text: string; type: 'success' | 'error' } | null>(null);

  const [nameSearch, setNameSearch] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const [selectedPlayer, setSelectedPlayer] = useState<Player | null>(null);
  const dropdownRef = useRef<HTMLDivElement>(null);
  const selectedPlayerName = selectedPlayer?.name || players.find(p => p.id === playerId)?.name || (playerId ? `Jugador #${playerId}` : 'Seleccionar jugador');

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target as Node)) {
        setIsDropdownOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const currentEffectivePrice = orderType === 'LIMIT' && limitPrice !== '' ? Number(limitPrice) : (price || 0);
  const subtotal = currentEffectivePrice * quantity;
  const commission = subtotal * 0.005;
  const total = orderSide === 'BUY' ? subtotal + commission : subtotal - commission;
  const totalOwnSellQuantity = orderBook?.sellLevels ? orderBook.sellLevels.reduce((acc, lvl) => acc + (lvl.ownQuantity || 0), 0) : 0;
  const totalOwnBuyQuantity = orderBook?.buyLevels ? orderBook.buyLevels.reduce((acc, lvl) => acc + (lvl.ownQuantity || 0), 0) : 0;

  useEffect(() => {
    getPortfolio().then(setPortfolio).catch(() => {});
    if (initialPlayerId) {
        getPlayerDetail(initialPlayerId).then(p => {
            setSelectedPlayer(p);
            setPlayers(prev => prev.find(pl => pl.id === p.id) ? prev : [p, ...prev]);
        });
    }
  }, [initialPlayerId]);

  const totalSellStock = orderBook?.sellLevels ? orderBook.sellLevels.reduce((acc, lvl) => acc + lvl.totalQuantity, 0) : 0;
  const showStockWarning = orderSide === 'BUY' && orderType === 'MARKET' && quantity > totalSellStock && totalSellStock > 0;

  const fetchPlayers = async (search: string, pg: number) => {
    try {
      setLoading(true);
      const data = await getPlayers({ name: search, page: pg, size: 20 });
      let newPlayers = data.content;
      if (initialPlayerId && !newPlayers.find(p => p.id === initialPlayerId)) {
         const p = await getPlayerDetail(initialPlayerId);
         newPlayers = [p, ...newPlayers];
      }
      setPlayers(newPlayers);
      setTotalPages(data.totalPages);
    } catch (err) {
      console.error("Error loading players:", err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchPlayers(nameSearch, page);
  }, [nameSearch, page]);

  useEffect(() => {
    if (playerId) {
      const fetchMarketData = () => {
        getPrice(Number(playerId)).then(setPrice);
        getLastTrade(Number(playerId)).then(setLastTrade);
        getOrderBook(Number(playerId)).then(setOrderBook);
      };
      fetchMarketData();
      const interval = setInterval(fetchMarketData, 4000);
      return () => clearInterval(interval);
    } else {
      setPrice(null);
      setLastTrade(null);
      setOrderBook(null);
    }
  }, [playerId]);

  const handleSubmitOrder = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!playerId || quantity <= 0) return;
    if (orderType === 'LIMIT' && (limitPrice === '' || Number(limitPrice) <= 0)) {
      setMessage({ text: 'Ingrese un precio límite válido', type: 'error' });
      return;
    }
    setLoading(true);
    setMessage(null);
    try {
      const res: any = await createOrder({
        playerId: Number(playerId),
        side: orderSide,
        type: orderType,
        price: orderType === 'LIMIT' ? Number(limitPrice) : undefined,
        quantity: Number(quantity)
      });
      const successText = res?.motivo || 'Orden ejecutada / colocada con éxito';
      setMessage({ text: successText, type: 'success' });
      getPortfolio().then(setPortfolio).catch(() => {});
      if (playerId) {
        getOrderBook(Number(playerId)).then(setOrderBook);
        getPrice(Number(playerId)).then(setPrice);
        getLastTrade(Number(playerId)).then(setLastTrade);
      }
    } catch (err: any) {
      setMessage({ text: getErrorMessage(err), type: 'error' });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div style={{ padding: 'var(--space-lg)' }}>
      <h1>Mercado</h1>
      {message && <p style={{ color: message.type === 'error' ? 'var(--color-negative)' : 'var(--color-positive)' }}>{message.text}</p>}
      
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '20px' }}>
        <div className="card" style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
          <div ref={dropdownRef} style={{ position: 'relative' }}>
            <div 
              onClick={() => setIsDropdownOpen(!isDropdownOpen)}
              className="input-field"
              style={{ cursor: 'pointer', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}
            >
              <span>{playerId !== '' ? `Seleccionado: ${selectedPlayerName}` : 'Seleccionar jugador...'}</span>
              <span>▼</span>
            </div>

            {isDropdownOpen && (
              <div style={{
                position: 'absolute',
                top: '100%',
                left: 0,
                right: 0,
                backgroundColor: 'var(--color-surface, #ffffff)',
                color: 'var(--color-text, #1e293b)',
                border: '1px solid var(--color-border, #e2e8f0)',
                borderRadius: '4px',
                zIndex: 100,
                padding: '10px',
                boxShadow: '0 4px 12px rgba(0,0,0,0.1)',
                marginTop: '4px',
                display: 'flex',
                flexDirection: 'column',
                gap: '8px'
              }}>
                <input 
                    className="input-field"
                    placeholder="Escribe para buscar jugador..." 
                    value={nameSearch}
                    autoFocus
                    onFocus={() => setIsDropdownOpen(true)}
                    onChange={(e) => { 
                      setNameSearch(e.target.value); 
                      setPage(0); 
                      setIsDropdownOpen(true); 
                    }} 
                />

                <div style={{ maxHeight: '200px', overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: '4px' }}>
                  <div 
                    onClick={() => { setPlayerId(''); setSelectedPlayer(null); setIsDropdownOpen(false); }}
                    style={{ padding: '6px 8px', cursor: 'pointer', borderRadius: '4px', color: 'var(--color-text-muted, #64748b)' }}
                  >
                    -- Ninguno / Deseleccionar --
                  </div>
                  {players.map(p => (
                    <div 
                      key={p.id}
                      onClick={() => { setPlayerId(p.id); setSelectedPlayer(p); setIsDropdownOpen(false); }}
                      style={{
                        padding: '6px 8px',
                        cursor: 'pointer',
                        backgroundColor: playerId === p.id ? 'var(--color-primary, #3b82f6)' : 'transparent',
                        borderRadius: '4px',
                        color: playerId === p.id ? '#fff' : 'inherit'
                      }}
                    >
                      {p.name} ({p.team || 'Sin equipo'} - {p.position || 'N/A'})
                    </div>
                  ))}
                  {players.length === 0 && (
                    <div style={{ padding: '8px', textAlign: 'center', color: '#64748b' }}>No se encontraron jugadores</div>
                  )}
                </div>
                
                <div style={{ borderTop: '1px solid var(--color-border, #e2e8f0)', paddingTop: '8px' }}>
                  <Pagination currentPage={page} totalPages={totalPages} onPageChange={setPage} />
                </div>
              </div>
            )}
          </div>

          {price !== null && <p>Cotización de referencia: <strong>${price}</strong></p>}
          {lastTrade !== null && <p>Último precio operado: <strong>${lastTrade}</strong></p>}
          {portfolio !== null && <p>Saldo disponible: <strong>${portfolio.saldoDisponible.toFixed(2)}</strong></p>}
          
          <form onSubmit={handleSubmitOrder} style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            <div style={{ display: 'flex', gap: '10px' }}>
              <label>
                <input type="radio" value="BUY" checked={orderSide === 'BUY'} onChange={() => setOrderSide('BUY')} /> Comprar
              </label>
              <label>
                <input type="radio" value="SELL" checked={orderSide === 'SELL'} onChange={() => setOrderSide('SELL')} /> Vender
              </label>
            </div>

            <div style={{ display: 'flex', gap: '10px' }}>
              <label>
                <input type="radio" value="MARKET" checked={orderType === 'MARKET'} onChange={() => setOrderType('MARKET')} /> Precio Mercado
              </label>
              <label>
                <input type="radio" value="LIMIT" checked={orderType === 'LIMIT'} onChange={() => setOrderType('LIMIT')} /> Precio Límite
              </label>
            </div>

            {orderType === 'LIMIT' && (
              <NumberInput 
                min={0}
                step={0.01}
                placeholder="Precio límite (±50% banda)" 
                value={limitPrice} 
                onChange={(val) => setLimitPrice(val)} 
              />
            )}

            <NumberInput 
              min={1}
              step={1}
              placeholder="Cantidad" 
              value={quantity} 
              onChange={(val) => setQuantity(val === '' ? 1 : Number(val))} 
            />
            
            {subtotal > 0 && (
                <div className="card" style={{ padding: '10px' }}>
                    <p>Subtotal: ${subtotal.toFixed(2)}</p>
                    <p>Comisión (0.5%): ${commission.toFixed(2)}</p>
                    <strong>{orderSide === 'BUY' ? 'Total a pagar' : 'Total a recibir'}: ${total.toFixed(2)}</strong>
                </div>
            )}

            {orderSide === 'BUY' && totalOwnSellQuantity > 0 && (
                <div style={{ padding: '8px', backgroundColor: 'var(--color-warning-bg, #fef3c7)', color: 'var(--color-warning-text, #92400e)', borderRadius: '4px', fontSize: '13px' }}>
                    {totalOwnSellQuantity} de las ofertas más baratas son tuyas y se omitirán.
                </div>
            )}

            {orderSide === 'SELL' && totalOwnBuyQuantity > 0 && (
                <div style={{ padding: '8px', backgroundColor: 'var(--color-warning-bg, #fef3c7)', color: 'var(--color-warning-text, #92400e)', borderRadius: '4px', fontSize: '13px' }}>
                    {totalOwnBuyQuantity} de las ofertas más altas son tuyas y se omitirán.
                </div>
            )}

            {showStockWarning && (
                <div style={{ padding: '8px', backgroundColor: 'var(--color-warning-bg, #fef3c7)', color: 'var(--color-warning-text, #92400e)', borderRadius: '4px', fontSize: '13px' }}>
                    Solo hay {totalSellStock} disponibles; se comprará lo que haya y el resto se cancelará.
                </div>
            )}
            
            <button className="btn btn-primary" type="submit" disabled={loading || !playerId}>
              {orderSide === 'BUY' ? 'Enviar Compra' : 'Enviar Venta'}
            </button>
          </form>
        </div>

            {/* Caja de Puntas (Order Book) */}
        <div>
          <h3>Caja de Puntas</h3>
          {playerId ? (
            orderBook ? (
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '10px' }}>
                <div className="card">
                  <h4 style={{ color: 'green' }}>Compra</h4>
                  <table className="table-base">
                    <thead><tr><th className="numeric">Precio</th><th className="numeric">Cant</th></tr></thead>
                    <tbody>
                      {orderBook.buyLevels.map((lvl, idx) => (
                        <tr key={idx}>
                          <td className="numeric">${lvl.price.toFixed(2)}</td>
                          <td className="numeric">
                            {lvl.totalQuantity}
                            {(lvl.ownQuantity || 0) > 0 && <span style={{ fontSize: '12px', color: 'var(--color-text-muted, #64748b)', marginLeft: '6px' }}>(tuyas: {lvl.ownQuantity})</span>}
                          </td>
                        </tr>
                      ))}
                      {orderBook.buyLevels.length === 0 && <tr><td colSpan={2} style={{textAlign:'center'}}>Sin ofertas</td></tr>}
                    </tbody>
                  </table>
                </div>
                <div className="card">
                  <h4 style={{ color: 'red' }}>Venta</h4>
                  <table className="table-base">
                    <thead><tr><th className="numeric">Precio</th><th className="numeric">Cant</th></tr></thead>
                    <tbody>
                      {orderBook.sellLevels.map((lvl, idx) => (
                        <tr key={idx}>
                          <td className="numeric">${lvl.price.toFixed(2)}</td>
                          <td className="numeric">
                            {lvl.totalQuantity}
                            {(lvl.ownQuantity || 0) > 0 && <span style={{ fontSize: '12px', color: 'var(--color-text-muted, #64748b)', marginLeft: '6px' }}>(tuyas: {lvl.ownQuantity})</span>}
                          </td>
                        </tr>
                      ))}
                      {orderBook.sellLevels.length === 0 && <tr><td colSpan={2} style={{textAlign:'center'}}>Sin ofertas</td></tr>}
                    </tbody>
                  </table>
                </div>
              </div>
            ) : <p>Cargando libro...</p>
          ) : <p>Seleccione un jugador</p>}
        </div>
      </div>
    </div>
  );
}
