import React, { useState } from 'react';
import { JobStatusPanel } from './JobStatusPanel';
import { AdminActions } from './AdminActions';
import { StrategySelector } from './StrategySelector';
import { PlayerLinksAdmin } from './PlayerLinksAdmin';
import { MetricsPanel } from './MetricsPanel';
import { CollapsibleSection } from '../CollapsibleSection';

export const AdminPanel: React.FC = () => {
  const [busy, setBusy] = useState<boolean>(false);
  const [busyDesc, setBusyDesc] = useState<string | undefined>(undefined);
  const [jobsVersion, setJobsVersion] = useState<number>(0);

  const handleStatusUpdate = (isBusy: boolean, desc?: string) => {
    setBusy(isBusy);
    setBusyDesc(desc);
  };

  const handleJobFinished = () => {
    setJobsVersion(prev => prev + 1);
  };

  const section1Badge = busy ? (
    <span style={{ fontSize: '13px', color: 'var(--color-primary)', fontWeight: 500 }}>
      ● En curso: {busyDesc || 'Activo'}
    </span>
  ) : undefined;

  return (
    <div style={{ marginTop: 'var(--space-lg)', borderTop: '2px dashed var(--color-border)', paddingTop: 'var(--space-lg)' }}>
      <h2>Administración</h2>

      <CollapsibleSection title="Procesos y estrategia" badge={section1Badge}>
        <JobStatusPanel
          embedded={true}
          onJobFinished={handleJobFinished}
          onStatusUpdate={handleStatusUpdate}
        />
        <hr style={{ border: 'none', borderTop: '1px solid var(--color-border)', margin: '16px 0' }} />
        <AdminActions
          embedded={true}
          busy={busy}
          busyDesc={busyDesc}
          onTriggered={handleJobFinished}
        />
        <hr style={{ border: 'none', borderTop: '1px solid var(--color-border)', margin: '16px 0' }} />
        <StrategySelector
          embedded={true}
          jobsVersion={jobsVersion}
        />
      </CollapsibleSection>

      <CollapsibleSection title="Gestión de vínculos WhoScored">
        <PlayerLinksAdmin
          embedded={true}
          busy={busy}
          busyDesc={busyDesc}
          jobsVersion={jobsVersion}
          onRelinkTriggered={handleJobFinished}
        />
      </CollapsibleSection>

      <CollapsibleSection title="Métricas">
        <MetricsPanel
          embedded={true}
          jobsVersion={jobsVersion}
        />
      </CollapsibleSection>
    </div>
  );
};
