import React, { useEffect, useState } from 'react';
import { getJobs } from '../../api/adminService';
import type { AdminJobsStatus, AdminJob, JobStatus } from '../../types/admin';
import { CheckCircle2, XCircle, Clock, AlertTriangle, Loader2, MinusCircle } from 'lucide-react';

interface JobStatusPanelProps {
  onJobFinished: () => void;
  onStatusUpdate: (isBusy: boolean, desc?: string) => void;
  embedded?: boolean;
}

const translateStatus = (status: JobStatus): string => {
  switch (status) {
    case 'PENDING': return 'Pendiente';
    case 'RUNNING': return 'En curso';
    case 'SUCCESS': return 'OK';
    case 'SUCCESS_WITH_WARNINGS': return 'OK con advertencias';
    case 'FAILED': return 'Error';
    case 'SKIPPED': return 'No ejecutado';
    default: return status;
  }
};

const getStatusIcon = (status: JobStatus) => {
  switch (status) {
    case 'SUCCESS': return <CheckCircle2 size={16} color="var(--color-positive)" />;
    case 'SUCCESS_WITH_WARNINGS': return <AlertTriangle size={16} color="#eab308" />;
    case 'FAILED': return <XCircle size={16} color="var(--color-negative)" />;
    case 'RUNNING': return <Loader2 size={16} className="spin" color="var(--color-primary)" />;
    case 'PENDING': return <Clock size={16} color="var(--color-text-muted)" />;
    case 'SKIPPED': return <MinusCircle size={16} color="var(--color-text-muted)" />;
    default: return null;
  }
};

export const JobStatusPanel: React.FC<JobStatusPanelProps> = ({ onJobFinished, onStatusUpdate, embedded = false }) => {
  const [jobsStatus, setJobsStatus] = useState<AdminJobsStatus | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let timer: ReturnType<typeof setTimeout> | null = null;
    let isMounted = true;

    const poll = async () => {
      try {
        const data = await getJobs();
        if (!isMounted) return;
        setJobsStatus(data);
        setError(null);

        const isRunning = data.current !== null;
        onStatusUpdate(isRunning, data.current?.description);

        if (isRunning) {
          timer = setTimeout(poll, 3000);
        } else {
          timer = setTimeout(poll, 5000);
        }
      } catch (err: unknown) {
        if (!isMounted) return;
        const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
        const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al obtener estado de procesos');
        setError(errorText ?? 'Error al obtener estado de procesos');
        timer = setTimeout(poll, 5000);
      }
    };

    poll();

    return () => {
      isMounted = false;
      if (timer) clearTimeout(timer);
    };
  }, []);

  const [prevRunning, setPrevRunning] = useState(false);
  useEffect(() => {
    const isRunning = jobsStatus?.current !== null;
    if (prevRunning && !isRunning) {
      onJobFinished();
    }
    setPrevRunning(Boolean(isRunning));
  }, [jobsStatus?.current]);

  if (!jobsStatus) {
    return <div className={embedded ? '' : "card"} style={{ marginBottom: 'var(--space-md)' }}><p>Cargando estado de procesos...</p></div>;
  }

  const { current, lastByType } = jobsStatus;

  return (
    <div className={embedded ? '' : "card"} style={{ marginBottom: embedded ? 0 : 'var(--space-md)' }}>
      {embedded ? (
        <h4 style={{ fontSize: '1.1rem', margin: '0 0 12px 0' }}>Estado de Procesos Asíncronos</h4>
      ) : (
        <h3>Estado de Procesos Asíncronos</h3>
      )}
      {error && <p style={{ color: 'var(--color-negative)', fontSize: '13px' }}>{error}</p>}

      {current ? (
        <div style={{ background: '#eff6ff', border: '1px solid #bfdbfe', padding: '12px', borderRadius: 'var(--radius-sm)', marginBottom: '16px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '8px' }}>
            <Loader2 size={20} className="spin" color="var(--color-primary)" />
            <strong>Proceso en curso: {current.description}</strong>
            <span style={{ marginLeft: 'auto', fontSize: '13px', color: 'var(--color-text-muted)' }}>
              Iniciado: {new Date(current.startedAt).toLocaleTimeString()}
            </span>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: '6px', marginTop: '8px' }}>
            {current.steps.map((step, idx) => (
              <div key={idx} style={{ display: 'flex', alignItems: 'center', gap: '8px', fontSize: '13px', background: 'white', padding: '6px 10px', borderRadius: 'var(--radius-sm)' }}>
                {getStatusIcon(step.status)}
                <span style={{ fontWeight: 500 }}>{step.description}</span>
                <span style={{ color: 'var(--color-text-muted)', marginLeft: '4px' }}>[{translateStatus(step.status)}]</span>
                {step.detail && <span style={{ marginLeft: 'auto', color: 'var(--color-text-muted)', fontSize: '12px' }}>{step.detail}</span>}
              </div>
            ))}
          </div>
        </div>
      ) : (
        <p style={{ color: 'var(--color-text-muted)', fontSize: '14px', marginBottom: '16px' }}>No hay ningún proceso en curso.</p>
      )}

      {lastByType && lastByType.length > 0 && (
        <div>
          <h4 style={{ fontSize: '1rem', margin: '12px 0 8px 0' }}>Últimos Resultados por Tipo</h4>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(280px, 1fr))', gap: '10px' }}>
            {lastByType.map((job: AdminJob) => (
              <div key={job.id} style={{ background: 'var(--color-bg)', border: '1px solid var(--color-border)', padding: '10px', borderRadius: 'var(--radius-sm)', fontSize: '13px' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '6px', marginBottom: '4px' }}>
                  {getStatusIcon(job.status)}
                  <strong style={{ fontSize: '13px' }}>{job.description}</strong>
                  <span style={{ marginLeft: 'auto', fontSize: '12px', color: 'var(--color-text-muted)' }}>
                    {job.finishedAt ? new Date(job.finishedAt).toLocaleTimeString() : ''}
                  </span>
                </div>
                <div style={{ color: 'var(--color-text-muted)', marginBottom: '6px' }}>
                  Estado: {translateStatus(job.status)}
                </div>
                {job.steps && job.steps.map((s, i) => (
                  <div key={i} style={{ fontSize: '12px', color: 'var(--color-text)', display: 'flex', justifyContent: 'space-between', borderTop: '1px dashed var(--color-border)', paddingTop: '2px', marginTop: '2px' }}>
                    <span>{s.description}: {translateStatus(s.status)}</span>
                    {s.detail && <span style={{ color: 'var(--color-text-muted)' }}>{s.detail}</span>}
                  </div>
                ))}
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
