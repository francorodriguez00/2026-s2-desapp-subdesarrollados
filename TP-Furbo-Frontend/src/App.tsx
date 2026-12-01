import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import Login from './pages/Login';
import Register from './pages/Register';
import MainLayout from './layouts/MainLayout';
import HomePage from './pages/HomePage';
import PlayersPage from './pages/PlayersPage';
import PlayerDetailPage from './pages/PlayerDetailPage';
import MarketPage from './pages/MarketPage';
import PortfolioPage from './pages/PortfolioPage';
import TransactionsPage from './pages/TransactionsPage';
import OperationsPage from './pages/OperationsPage';
import { useEffect, useState } from 'react';
import { depositCredits, getPortfolio } from './api/userService';
import { isSuperuser } from './api/authService';
import { AdminPanel } from './components/admin/AdminPanel';
import { ErrorBoundary } from './components/ErrorBoundary';
import { NumberInput } from './components/NumberInput';

const PrivateRoute = ({ children }: { children: React.ReactNode }) => {
  return sessionStorage.getItem('token') ? children : <Navigate to="/login" />;
};

const HomePage = () => {
  const [data, setData] = useState<{ balance: number, totalInvertido: number, userName?: string } | null>(null);
  const [deposito, setDeposito] = useState<number>(0);
  const [user, setUser] = useState<{ name: string } | null>(null);

  const loadData = async () => {
      try {
          const port = await getPortfolio();
          setData({ balance: port.saldoDisponible, totalInvertido: port.totalInvertido, userName: port.userName });
          setUser({ name: port.userName || sessionStorage.getItem('name') || sessionStorage.getItem('email') || 'Usuario' });
      } catch (e) {
          console.error(e);
      }
  };

  useEffect(() => { loadData(); }, []);

  const handleDeposit = async () => {
      await depositCredits(deposito);
      setDeposito(0);
      loadData();
  };

  return (
    <div style={{ padding: 'var(--space-md)' }}>
      <h1>Bienvenido a FURBO, {user?.name}</h1>
      <div className="card">
        <p>Créditos Disponibles: {data ? `${data.balance.toFixed(2)} créditos` : '...'}</p>
        <p>Créditos Invertidos: {data ? `${data.totalInvertido.toFixed(2)} créditos` : '...'}</p>
        <p><strong>Total Valorizado: {data ? `${(data.balance + data.totalInvertido).toFixed(2)} créditos` : '...'}</strong></p>
      </div>
      <div style={{ marginTop: 'var(--space-sm)', display: 'flex', gap: '8px', maxWidth: '300px' }}>
           <NumberInput
              min={0}
              value={deposito}
              onChange={(val: number | '') => setDeposito(val === '' ? 0 : val)}
          />
          <button className="btn btn-primary" onClick={handleDeposit}>Depositar</button>
      </div>
      {isSuperuser() && <AdminPanel />}
    </div>
  );
};

export default function App() {
  return (
      <ErrorBoundary>
        <BrowserRouter>
          <Routes>
            <Route path="/login" element={<Login />} />
            <Route path="/register" element={<Register />} />
            <Route element={<PrivateRoute><MainLayout /></PrivateRoute>}>
              <Route path="/" element={<HomePage />} />
              <Route path="/portfolio" element={<PortfolioPage />} />
              <Route path="/players" element={<PlayersPage />} />
              <Route path="/players/:id" element={<PlayerDetailPage />} />
              <Route path="/market" element={<MarketPage />} />
              <Route path="/transactions" element={<TransactionsPage />} />
              <Route path="/operations" element={<OperationsPage />} />
            </Route>
          </Routes>
        </BrowserRouter>
      </ErrorBoundary>
  );
}
