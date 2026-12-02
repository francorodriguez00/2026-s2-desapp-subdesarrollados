import { useEffect, useState } from 'react';
import { depositCredits, getPortfolio } from '../api/userService';
import { isSuperuser } from '../api/authService';
import { AdminPanel } from '../components/admin/AdminPanel';
import { CreditsCard } from '../components/home/CreditsCard';
import { TopRankingCard } from '../components/home/TopRankingCard';
import { TrendsCard } from '../components/home/TrendsCard';
import { MarketCard } from '../components/home/MarketCard';

export default function HomePage() {
  const [data, setData] = useState<{ balance: number; totalInvertido: number; userName?: string } | null>(null);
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

  useEffect(() => {
    loadData();
  }, []);

  const handleDeposit = async () => {
    await depositCredits(deposito);
    setDeposito(0);
    loadData();
  };

  return (
    <div style={{ padding: 'var(--space-md)' }}>
      <h1>Bienvenido a FURBO, {user?.name}</h1>
      <div className="home-grid">
        <CreditsCard data={data} deposito={deposito} setDeposito={(val) => setDeposito(val === '' ? 0 : val)} onDeposit={handleDeposit} />
        <TopRankingCard />
        <TrendsCard />
        <MarketCard />
      </div>
      {isSuperuser() && <AdminPanel />}
    </div>
  );
}
