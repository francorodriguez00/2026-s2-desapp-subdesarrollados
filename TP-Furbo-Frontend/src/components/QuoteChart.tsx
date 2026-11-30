import React from 'react';
import type { PlayerQuote } from '../types/player';

interface QuoteChartProps {
  quotes: PlayerQuote[];
}

export const QuoteChart: React.FC<QuoteChartProps> = ({ quotes }) => {
  if (!quotes || quotes.length === 0) {
    return (
      <div className="card" style={{ textAlign: 'center', padding: '40px', color: 'var(--color-text-muted)', fontStyle: 'italic' }}>
        Sin cotizaciones todavía
      </div>
    );
  }

  const prices = quotes.map(q => q.price);
  const minPrice = Math.min(...prices);
  const maxPrice = Math.max(...prices);
  const priceRange = maxPrice - minPrice;

  // Y scale with 5% margin top and bottom
  const margin = priceRange === 0 ? maxPrice * 0.1 || 1 : priceRange * 0.05;
  const yMin = minPrice - margin;
  const yMax = maxPrice + margin;
  const ySpan = yMax - yMin === 0 ? 1 : yMax - yMin;

  const svgWidth = 600;
  const svgHeight = 240;
  const paddingLeft = 60;
  const paddingRight = 30;
  const paddingTop = 20;
  const paddingBottom = 40;

  const chartWidth = svgWidth - paddingLeft - paddingRight;
  const chartHeight = svgHeight - paddingTop - paddingBottom;

  const points = quotes.map((q, index) => {
    const x = quotes.length === 1 
      ? paddingLeft + chartWidth / 2 
      : paddingLeft + (index / (quotes.length - 1)) * chartWidth;
    const y = paddingTop + chartHeight - ((q.price - yMin) / ySpan) * chartHeight;
    return { x, y, quote: q };
  });

  const polylinePoints = points.map(p => `${p.x},${p.y}`).join(' ');

  const isPositive = quotes.length > 1 ? quotes[quotes.length - 1].price >= quotes[0].price : true;
  const lineColor = isPositive ? 'var(--color-positive, #16a34a)' : 'var(--color-negative, #dc2626)';

  const formatDateLabel = (dateStr: string) => {
    try {
      const d = new Date(dateStr);
      return d.toLocaleDateString('es-AR', { day: '2-digit', month: '2-digit', year: '2-digit' });
    } catch {
      return dateStr;
    }
  };

  const firstDate = formatDateLabel(quotes[0].calculatedAt);
  const lastDate = formatDateLabel(quotes[quotes.length - 1].calculatedAt);

  return (
    <div className="card" style={{ padding: '16px', overflowX: 'auto' }}>
      <svg viewBox={`0 0 ${svgWidth} ${svgHeight}`} width="100%" height="240" style={{ overflow: 'visible' }}>
        {/* Guías horizontales y Eje Y */}
        <line x1={paddingLeft} y1={paddingTop} x2={paddingLeft} y2={svgHeight - paddingBottom} stroke="var(--color-border)" strokeWidth="1" />
        <line x1={paddingLeft} y1={svgHeight - paddingBottom} x2={svgWidth - paddingRight} y2={svgHeight - paddingBottom} stroke="var(--color-border)" strokeWidth="1" />

        {/* Guía media y etiquetas de precio */}
        <text x={paddingLeft - 10} y={paddingTop + 5} fontSize="11" fill="var(--color-text-muted)" textAnchor="end">
          {maxPrice.toFixed(2)}
        </text>
        <line x1={paddingLeft} y1={paddingTop} x2={svgWidth - paddingRight} y2={paddingTop} stroke="var(--color-border)" strokeWidth="1" strokeDasharray="4 4" opacity="0.5" />

        <text x={paddingLeft - 10} y={svgHeight - paddingBottom + 5} fontSize="11" fill="var(--color-text-muted)" textAnchor="end">
          {minPrice.toFixed(2)}
        </text>

        {/* Línea de cotizaciones */}
        {points.length > 1 && (
          <polyline
            fill="none"
            stroke={lineColor}
            strokeWidth="2.5"
            points={polylinePoints}
          />
        )}

        {/* Puntos y tooltips (<title>) */}
        {points.map((p, idx) => (
          <g key={idx}>
            <circle
              cx={p.x}
              cy={p.y}
              r={quotes.length === 1 ? 5 : 4}
              fill={lineColor}
              stroke="#ffffff"
              strokeWidth="2"
              style={{ cursor: 'pointer' }}
            >
              <title>
                {`Fecha: ${new Date(p.quote.calculatedAt).toLocaleString('es-AR')}\nPrecio: $${p.quote.price.toFixed(2)}\nEstrategia: ${p.quote.strategyCode} v${p.quote.strategyVersion}\nDisparador: ${p.quote.trigger}`}
              </title>
            </circle>
          </g>
        ))}

        {/* Eje X fechas */}
        <text x={paddingLeft} y={svgHeight - 15} fontSize="11" fill="var(--color-text-muted)" textAnchor="start">
          {firstDate}
        </text>
        <text x={svgWidth - paddingRight} y={svgHeight - 15} fontSize="11" fill="var(--color-text-muted)" textAnchor="end">
          {lastDate}
        </text>
      </svg>
    </div>
  );
};
/* El eje X es por índice (puntos equiespaciados), no por tiempo real. */
