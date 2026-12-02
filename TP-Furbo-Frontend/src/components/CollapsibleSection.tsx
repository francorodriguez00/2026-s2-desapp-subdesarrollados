import React, { useState } from 'react';
import { ChevronDown, ChevronRight } from 'lucide-react';

interface CollapsibleSectionProps {
  title: string;
  badge?: React.ReactNode;
  defaultOpen?: boolean;
  children: React.ReactNode;
}

export const CollapsibleSection: React.FC<CollapsibleSectionProps> = ({
  title,
  badge,
  defaultOpen = false,
  children
}) => {
  const [isOpen, setIsOpen] = useState<boolean>(defaultOpen);

  return (
    <details
      className="card"
      open={isOpen}
      onToggle={(e) => setIsOpen(e.currentTarget.open)}
      style={{ marginBottom: 'var(--space-md)' }}
    >
      <summary
        style={{
          cursor: 'pointer',
          listStyle: 'none',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          padding: '4px 0',
          userSelect: 'none'
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: '12px', flexWrap: 'wrap' }}>
          <h3 style={{ margin: 0, borderBottom: 'none', paddingBottom: 0, fontSize: '1.2rem' }}>
            {title}
          </h3>
          {badge}
        </div>
        <div>
          {isOpen ? <ChevronDown size={20} /> : <ChevronRight size={20} />}
        </div>
      </summary>
      <div style={{ marginTop: 'var(--space-md)' }}>
        {children}
      </div>
      <style>{`
        details summary::-webkit-details-marker {
          display: none;
        }
      `}</style>
    </details>
  );
};
