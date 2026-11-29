import React, { useState } from 'react';
import { JobStatusPanel } from './JobStatusPanel';
import { AdminActions } from './AdminActions';
import { StrategySelector } from './StrategySelector';
import { PlayerLinksAdmin } from './PlayerLinksAdmin';
import { MetricsPanel } from './MetricsPanel';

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

  return (
    <div style={{ marginTop: 'var(--space-lg)', borderTop: '2px dashed var(--color-border)', paddingTop: 'var(--space-lg)' }}>
      <h2>Administración</h2>
      <JobStatusPanel
        onJobFinished={handleJobFinished}
        onStatusUpdate={handleStatusUpdate}
      />
      <AdminActions
        busy={busy}
        busyDesc={busyDesc}
        onTriggered={handleJobFinished}
      />
      <StrategySelector
        jobsVersion={jobsVersion}
      />
      <PlayerLinksAdmin
        busy={busy}
        busyDesc={busyDesc}
        jobsVersion={jobsVersion}
        onRelinkTriggered={handleJobFinished}
      />
      <MetricsPanel
        jobsVersion={jobsVersion}
      />
    </div>
  );
};
