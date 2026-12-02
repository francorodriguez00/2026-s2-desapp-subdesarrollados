import React from 'react';
import { ArrowUp, ArrowDown } from 'lucide-react';

interface PriceChangeProps {
  variationPercent: number | null | undefined;
  nullAsDash?: boolean;
}

export const PriceChange: React.FC<PriceChangeProps> = ({ variationPercent, nullAsDash = false }) => {
  if (variationPercent === null || variationPercent === undefined) {
    if (nullAsDash) {
      return <span style={{ color: 'var(--color-text-muted)' }}>—</span>;
    }
    return null;
  }

  const absVal = Math.abs(variationPercent).toLocaleString('es-AR', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  });

  if (variationPercent > 0) {
    return (
      <span style={{ color: 'var(--color-positive)', display: 'inline-flex', alignItems: 'center', gap: '2px', fontWeight: 500 }}>
        <ArrowUp size={16} />
        {`+${absVal}%`}
      </span>
    );
  }

  if (variationPercent < 0) {
    return (
      <span style={{ color: 'var(--color-negative)', display: 'inline-flex', alignItems: 'center', gap: '2px', fontWeight: 500 }}>
        <ArrowDown size={16} />
        {`-${absVal}%`}
      </span>
    );
  }

  return (
    <span style={{ color: 'var(--color-text-muted)', display: 'inline-flex', alignItems: 'center', gap: '2px', fontWeight: 500 }}>
      = 0,00%
    </span>
  );
};
