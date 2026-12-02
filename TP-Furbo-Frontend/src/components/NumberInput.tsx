import React, { useRef, useEffect } from 'react';

interface NumberInputProps {
  value: number | '';
  onChange: (val: number | '') => void;
  min?: number;
  step?: number;
  placeholder?: string;
  className?: string;
}

export const NumberInput: React.FC<NumberInputProps> = ({ value, onChange, min, step = 1, placeholder, className = 'input-field' }) => {
  const timeoutRef = useRef<any>(null);
  const intervalRef = useRef<any>(null);
  const valueRef = useRef(value);
  valueRef.current = value;

  const handleDecrement = () => {
    const current = valueRef.current === '' ? 0 : Number(valueRef.current);
    const next = current - step;
    if (min === undefined || next >= min) {
      onChange(Number(next.toFixed(2)));
    }
  };

  const handleIncrement = () => {
    const current = valueRef.current === '' ? 0 : Number(valueRef.current);
    const next = current + step;
    onChange(Number(next.toFixed(2)));
  };

  const startHolding = (action: () => void) => {
    action(); // Immediate action
    timeoutRef.current = setTimeout(() => {
      intervalRef.current = setInterval(action, 80); // Repeat every 80ms when holding
    }, 350); // Delay before continuous repeat
  };

  const stopHolding = () => {
    if (timeoutRef.current) clearTimeout(timeoutRef.current);
    if (intervalRef.current) clearInterval(intervalRef.current);
    timeoutRef.current = null;
    intervalRef.current = null;
  };

  useEffect(() => {
    return () => stopHolding();
  }, []);

  return (
    <div style={{ display: 'flex', alignItems: 'center', position: 'relative', width: '100%' }}>
      <input 
        type="number"
        className={className}
        style={{ width: '100%', paddingRight: '45px', boxSizing: 'border-box' }}
        value={value}
        min={min}
        step={step}
        placeholder={placeholder}
        onChange={(e) => {
          const val = e.target.value === '' ? '' : Number(e.target.value);
          if (min !== undefined && val !== '' && val < min) return;
          onChange(val);
        }}
      />
      <div style={{
        position: 'absolute',
        right: '1px',
        top: '1px',
        bottom: '1px',
        width: '36px',
        display: 'flex',
        flexDirection: 'column',
        borderLeft: '1px solid var(--color-border)',
        backgroundColor: '#f1f5f9',
        borderTopRightRadius: 'var(--radius-sm)',
        borderBottomRightRadius: 'var(--radius-sm)',
        overflow: 'hidden',
        userSelect: 'none'
      }}>
        <button 
          type="button" 
          onMouseDown={() => startHolding(handleIncrement)}
          onMouseUp={stopHolding}
          onMouseLeave={stopHolding}
          onTouchStart={() => startHolding(handleIncrement)}
          onTouchEnd={stopHolding}
          style={{
            flex: 1,
            border: 'none',
            background: 'transparent',
            cursor: 'pointer',
            fontSize: '11px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            borderBottom: '1px solid var(--color-border)',
            color: 'var(--color-text)'
          }}
          title="Subir"
        >
          ▲
        </button>
        <button 
          type="button" 
          onMouseDown={() => startHolding(handleDecrement)}
          onMouseUp={stopHolding}
          onMouseLeave={stopHolding}
          onTouchStart={() => startHolding(handleDecrement)}
          onTouchEnd={stopHolding}
          style={{
            flex: 1,
            border: 'none',
            background: 'transparent',
            cursor: 'pointer',
            fontSize: '11px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            color: 'var(--color-text)'
          }}
          title="Bajar"
        >
          ▼
        </button>
      </div>
    </div>
  );
};
