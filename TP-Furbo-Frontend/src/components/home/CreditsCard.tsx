import React from 'react';
import { NumberInput } from '../NumberInput';

interface CreditsCardProps {
  data: { balance: number; totalInvertido: number } | null;
  deposito: number;
  setDeposito: (val: number | '') => void;
  onDeposit: () => void;
}

export const CreditsCard: React.FC<CreditsCardProps> = ({ data, deposito, setDeposito, onDeposit }) => {
  return (
    <div className="card" style={{ display: 'flex', flexDirection: 'column', justifyContent: 'space-between', height: '100%', boxSizing: 'border-box' }}>
      <div>
        <h3 style={{ marginTop: 0 }}>Mis créditos</h3>
        <p>Créditos Disponibles: {data ? `${data.balance.toFixed(2)} créditos` : '...'}</p>
        <p>Créditos Invertidos: {data ? `${data.totalInvertido.toFixed(2)} créditos` : '...'}</p>
        <p><strong>Total Valorizado: {data ? `${(data.balance + data.totalInvertido).toFixed(2)} créditos` : '...'}</strong></p>
      </div>
      <div style={{ marginTop: 'var(--space-md)', display: 'flex', gap: '8px', maxWidth: '300px' }}>
        <NumberInput
          min={0}
          value={deposito}
          onChange={(val) => setDeposito(val === '' ? 0 : val)}
        />
        <button className="btn btn-primary" onClick={onDeposit}>Depositar</button>
      </div>
    </div>
  );
};
