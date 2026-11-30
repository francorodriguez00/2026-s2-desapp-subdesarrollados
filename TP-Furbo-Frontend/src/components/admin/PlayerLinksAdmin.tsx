import React, { useEffect, useState } from 'react';
import {
  getLinkSummary,
  startRelink,
  getPendingReviews,
  approveReview,
  rejectReview,
  getLinksToConfirm,
  confirmLink,
  unlink,
  getUnmatched,
  getUnmatchedCandidates,
  linkManually
} from '../../api/adminService';
import type {
  PlayerLinkSummary,
  ReviewItemGroup,
  ToConfirmItem,
  UnmatchedPlayer,
  UnmatchedCandidatesResponse
} from '../../types/admin';
import { Pagination } from '../Pagination';

interface PlayerLinksAdminProps {
  busy: boolean;
  busyDesc?: string;
  jobsVersion: number;
  onRelinkTriggered: () => void;
  embedded?: boolean;
}

export const PlayerLinksAdmin: React.FC<PlayerLinksAdminProps> = ({
  busy,
  busyDesc,
  jobsVersion,
  onRelinkTriggered,
  embedded = false
}) => {
  const [summary, setSummary] = useState<PlayerLinkSummary | null>(null);
  const [activeTab, setActiveTab] = useState<'reviews' | 'confirm' | 'unmatched'>('reviews');
  const [actionLoading, setActionLoading] = useState<boolean>(false);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  // Reviews tab state
  const [reviewsPage, setReviewsPage] = useState<number>(0);
  const [reviewsTotalPages, setReviewsTotalPages] = useState<number>(0);
  const [reviewGroups, setReviewGroups] = useState<ReviewItemGroup[]>([]);

  // Confirm tab state
  const [confirmPage, setConfirmPage] = useState<number>(0);
  const [confirmTotalPages, setConfirmTotalPages] = useState<number>(0);
  const [confirmItems, setConfirmItems] = useState<ToConfirmItem[]>([]);

  // Unmatched tab state
  const [unmatchedPage, setUnmatchedPage] = useState<number>(0);
  const [unmatchedTotalPages, setUnmatchedTotalPages] = useState<number>(0);
  const [unmatchedPlayers, setUnmatchedPlayers] = useState<UnmatchedPlayer[]>([]);
  const [unmatchedSearchQuery, setUnmatchedSearchQuery] = useState<string>('');
  const [expandedWsId, setExpandedWsId] = useState<number | null>(null);
  const [candidatesData, setCandidatesData] = useState<UnmatchedCandidatesResponse | null>(null);
  const [candidateSearchName, setCandidateSearchName] = useState<string>('');

  const loadSummary = async () => {
    try {
      const data = await getLinkSummary();
      setSummary(data);
    } catch (e) {
      console.error("Error loading summary", e);
    }
  };

  const loadReviews = async () => {
    try {
      const data = await getPendingReviews(reviewsPage, 10);
      setReviewGroups(data.content);
      setReviewsTotalPages(data.totalPages);
    } catch (e) {
      console.error("Error loading reviews", e);
    }
  };

  const loadConfirm = async () => {
    try {
      const data = await getLinksToConfirm(confirmPage, 10);
      setConfirmItems(data.content);
      setConfirmTotalPages(data.totalPages);
    } catch (e) {
      console.error("Error loading confirm items", e);
    }
  };

  const loadUnmatched = async () => {
    try {
      const data = await getUnmatched(unmatchedPage, 20);
      setUnmatchedPlayers(data.content);
      setUnmatchedTotalPages(data.totalPages);
    } catch (e) {
      console.error("Error loading unmatched players", e);
    }
  };

  useEffect(() => {
    loadSummary();
  }, [jobsVersion]);

  useEffect(() => {
    if (activeTab === 'reviews') loadReviews();
    if (activeTab === 'confirm') loadConfirm();
    if (activeTab === 'unmatched') loadUnmatched();
  }, [activeTab, reviewsPage, confirmPage, unmatchedPage, jobsVersion]);

  const handleRelink = async () => {
    setFeedback(null);
    try {
      await startRelink();
      setFeedback({ type: 'success', text: 'Proceso de revinculación iniciado.' });
      onRelinkTriggered();
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al iniciar revinculación');
      setFeedback({ type: 'error', text: errorText ?? 'Error al iniciar revinculación' });
    }
  };

  const handleApprove = async (externalId: string, candidatePlayerId: number) => {
    setActionLoading(true);
    setFeedback(null);
    try {
      await approveReview(externalId, candidatePlayerId);
      setFeedback({ type: 'success', text: 'Candidato aprobado y vinculado correctamente.' });
      loadSummary();
      loadReviews();
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al aprobar');
      setFeedback({ type: 'error', text: errorText ?? 'Error al aprobar' });
    } finally {
      setActionLoading(false);
    }
  };

  const handleReject = async (externalId: string, candidatePlayerId?: number) => {
    setActionLoading(true);
    setFeedback(null);
    try {
      await rejectReview(externalId, candidatePlayerId);
      setFeedback({ type: 'success', text: 'Rechazo aplicado correctamente.' });
      loadSummary();
      loadReviews();
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al rechazar');
      setFeedback({ type: 'error', text: errorText ?? 'Error al rechazar' });
    } finally {
      setActionLoading(false);
    }
  };

  const handleConfirmLink = async (externalId: string) => {
    setActionLoading(true);
    setFeedback(null);
    try {
      await confirmLink(externalId);
      setFeedback({ type: 'success', text: 'Vínculo confirmado correctamente.' });
      loadSummary();
      loadConfirm();
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al confirmar');
      setFeedback({ type: 'error', text: errorText ?? 'Error al confirmar' });
    } finally {
      setActionLoading(false);
    }
  };

  const handleUnlink = async (externalId: string) => {
    if (!window.confirm("¿Estás seguro de desvincular este jugador?")) return;
    setActionLoading(true);
    setFeedback(null);
    try {
      await unlink(externalId);
      setFeedback({ type: 'success', text: 'Jugador desvinculado correctamente.' });
      loadSummary();
      loadConfirm();
      loadUnmatched();
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al desvincular');
      setFeedback({ type: 'error', text: errorText ?? 'Error al desvincular' });
    } finally {
      setActionLoading(false);
    }
  };

  const handleToggleExpandUnmatched = async (wsId: number) => {
    if (expandedWsId === wsId) {
      setExpandedWsId(null);
      setCandidatesData(null);
    } else {
      setExpandedWsId(wsId);
      setCandidateSearchName('');
      try {
        const data = await getUnmatchedCandidates(wsId);
        setCandidatesData(data);
      } catch (e) {
        console.error("Error loading candidates", e);
      }
    }
  };

  const handleSearchCandidates = async (wsId: number, nameQuery: string) => {
    setCandidateSearchName(nameQuery);
    try {
      const data = await getUnmatchedCandidates(wsId, nameQuery);
      setCandidatesData(data);
    } catch (e) {
      console.error("Error searching candidates", e);
    }
  };

  const handleLinkManually = async (externalId: string, playerId: number) => {
    setActionLoading(true);
    setFeedback(null);
    try {
      await linkManually(externalId, playerId);
      setFeedback({ type: 'success', text: 'Vínculo manual realizado correctamente.' });
      setExpandedWsId(null);
      setCandidatesData(null);
      loadSummary();
      loadUnmatched();
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } | string } }).response?.data;
      const errorText = typeof msg === 'object' && msg !== null && 'message' in msg ? msg.message : String(msg || 'Error al vincular manualmente');
      setFeedback({ type: 'error', text: errorText ?? 'Error al vincular manualmente' });
    } finally {
      setActionLoading(false);
    }
  };

  const filteredUnmatchedPlayers = unmatchedPlayers.filter(p =>
    p.name.toLowerCase().includes(unmatchedSearchQuery.toLowerCase()) ||
    p.teamName.toLowerCase().includes(unmatchedSearchQuery.toLowerCase())
  );

  return (
    <div className={embedded ? '' : "card"} style={{ marginBottom: embedded ? 0 : 'var(--space-md)' }}>
      <div style={{ display: 'flex', justifyContent: embedded ? 'flex-end' : 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '10px', marginBottom: '16px' }}>
        {!embedded && <h3>Gestión de Vínculos WhoScored</h3>}
        <button
          className="btn btn-primary"
          onClick={handleRelink}
          disabled={busy}
        >
          Revincular
        </button>
      </div>

      {busy && (
        <p style={{ fontSize: '13px', color: 'var(--color-text-muted)', marginBottom: '12px', fontStyle: 'italic' }}>
          Hay un proceso en curso ({busyDesc || 'Activo'}). Algunas acciones están deshabilitadas.
        </p>
      )}

      {feedback && (
        <p style={{ color: feedback.type === 'success' ? 'var(--color-positive)' : 'var(--color-negative)', marginBottom: '12px', fontSize: '13px' }}>
          {feedback.text}
        </p>
      )}

      {summary && (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: '10px', marginBottom: '20px', background: 'var(--color-bg)', padding: '12px', borderRadius: 'var(--radius-sm)', border: '1px solid var(--color-border)' }}>
          <div>
            <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Jugadores Total</div>
            <div style={{ fontSize: '16px', fontWeight: 'bold' }}>{summary.players}</div>
          </div>
          <div>
            <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Con Vínculo</div>
            <div style={{ fontSize: '16px', fontWeight: 'bold', color: 'var(--color-positive)' }}>{summary.playersWithLink}</div>
          </div>
          <div>
            <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Sin Vínculo</div>
            <div style={{ fontSize: '16px', fontWeight: 'bold', color: 'var(--color-negative)' }}>{summary.playersWithoutLink}</div>
          </div>
          <div>
            <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>WS Total</div>
            <div style={{ fontSize: '16px', fontWeight: 'bold' }}>{summary.wsPlayersTotal}</div>
          </div>
          <div>
            <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>WS Vinculados</div>
            <div style={{ fontSize: '16px', fontWeight: 'bold', color: 'var(--color-positive)' }}>{summary.wsPlayersLinked}</div>
          </div>
          <div>
            <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>WS Sin Vincular</div>
            <div style={{ fontSize: '16px', fontWeight: 'bold', color: 'var(--color-negative)' }}>{summary.wsPlayersUnlinked}</div>
          </div>
          <div>
            <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Revisiones Pendientes</div>
            <div style={{ fontSize: '16px', fontWeight: 'bold', color: '#eab308' }}>{summary.pendingReviews}</div>
          </div>
          <div>
            <div style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>Por Confirmar</div>
            <div style={{ fontSize: '16px', fontWeight: 'bold', color: '#3b82f6' }}>{summary.linksToConfirm}</div>
          </div>
        </div>
      )}

      {/* Tabs */}
      <div style={{ display: 'flex', gap: '8px', borderBottom: '1px solid var(--color-border)', paddingBottom: '8px', marginBottom: '16px' }}>
        <button
          className={`btn ${activeTab === 'reviews' ? 'btn-primary' : ''}`}
          style={{ background: activeTab === 'reviews' ? undefined : '#e2e8f0', color: activeTab === 'reviews' ? undefined : 'var(--color-text)' }}
          onClick={() => setActiveTab('reviews')}
        >
          Revisiones Pendientes ({summary?.pendingReviews ?? 0})
        </button>
        <button
          className={`btn ${activeTab === 'confirm' ? 'btn-primary' : ''}`}
          style={{ background: activeTab === 'confirm' ? undefined : '#e2e8f0', color: activeTab === 'confirm' ? undefined : 'var(--color-text)' }}
          onClick={() => setActiveTab('confirm')}
        >
          Por Confirmar ({summary?.linksToConfirm ?? 0})
        </button>
        <button
          className={`btn ${activeTab === 'unmatched' ? 'btn-primary' : ''}`}
          style={{ background: activeTab === 'unmatched' ? undefined : '#e2e8f0', color: activeTab === 'unmatched' ? undefined : 'var(--color-text)' }}
          onClick={() => setActiveTab('unmatched')}
        >
          Sin Vincular ({summary?.wsPlayersUnlinked ?? 0})
        </button>
      </div>

      {/* Tab 1: Reviews */}
      {activeTab === 'reviews' && (
        <div>
          {reviewGroups.length === 0 ? (
            <p style={{ color: 'var(--color-text-muted)', fontStyle: 'italic' }}>No hay revisiones pendientes</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
              {reviewGroups.map((group) => (
                <div key={group.whoscoredPlayerId} style={{ border: '1px solid var(--color-border)', borderRadius: 'var(--radius-sm)', padding: '12px', background: 'var(--color-surface)' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '8px', borderBottom: '1px solid var(--color-border)', paddingBottom: '6px' }}>
                    <div>
                      <strong>WhoScored: {group.name}</strong> (ID: {group.whoscoredPlayerId})<br />
                      <span style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>
                        Equipos: {group.teamNames?.join(', ')} | Torneo: {group.tournamentName} | Pos: {group.positionText} | Min: {group.totalMinutes}
                      </span>
                    </div>
                    <button
                      className="btn btn-danger"
                      style={{ fontSize: '13px', padding: '6px 12px' }}
                      disabled={actionLoading || busy}
                      onClick={() => handleReject(String(group.whoscoredPlayerId))}
                    >
                      Rechazar todos
                    </button>
                  </div>

                  <div style={{ overflowX: 'auto' }}>
                    <table className="table-base" style={{ fontSize: '13px', width: '100%', tableLayout: 'fixed' }}>
                      <thead>
                        <tr>
                          <th style={{ width: '25%' }}>Candidato (DB)</th>
                          <th style={{ width: '20%' }}>Equipo</th>
                          <th style={{ width: '15%' }}>Pos / Liga</th>
                          <th style={{ width: '10%' }} className="numeric">Score</th>
                          <th style={{ width: '20%' }}>Motivo</th>
                          <th style={{ width: '10%' }}>Acción</th>
                        </tr>
                      </thead>
                      <tbody>
                        {group.candidates.map((cand) => (
                          <tr key={cand.playerId}>
                            <td style={{ wordBreak: 'break-word' }}>
                              <strong>{cand.name}</strong> (ID: {cand.playerId})
                              {cand.linkedToWhoscoredId && (
                                <div style={{ fontSize: '11px', color: 'var(--color-negative)' }}>
                                  ya vinculado a WhoScored {cand.linkedToWhoscoredId}
                                </div>
                              )}
                            </td>
                            <td style={{ wordBreak: 'break-word' }}>{cand.team}</td>
                            <td style={{ wordBreak: 'break-word' }}>{cand.position} / {cand.league}</td>
                            <td className="numeric">{cand.score.toFixed(2)}</td>
                            <td style={{ wordBreak: 'break-word' }}>{cand.reason}</td>
                            <td>
                              <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                                <button
                                  className="btn btn-primary"
                                  style={{ fontSize: '12px', padding: '6px 12px' }}
                                  disabled={actionLoading || busy}
                                  onClick={() => handleApprove(String(group.whoscoredPlayerId), cand.playerId)}
                                >
                                  Aprobar
                                </button>
                                <button
                                  className="btn btn-danger"
                                  style={{ fontSize: '12px', padding: '6px 12px' }}
                                  disabled={actionLoading || busy}
                                  onClick={() => handleReject(String(group.whoscoredPlayerId), cand.playerId)}
                                >
                                  Rechazar
                                </button>
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              ))}
              <Pagination currentPage={reviewsPage} totalPages={reviewsTotalPages} onPageChange={setReviewsPage} />
            </div>
          )}
        </div>
      )}

      {/* Tab 2: Confirm */}
      {activeTab === 'confirm' && (
        <div>
          {confirmItems.length === 0 ? (
            <p style={{ color: 'var(--color-text-muted)', fontStyle: 'italic' }}>No hay vínculos por confirmar</p>
          ) : (
            <div>
              <div style={{ overflowX: 'auto' }}>
                <table className="table-base" style={{ fontSize: '13px', width: '100%', tableLayout: 'fixed' }}>
                  <thead>
                    <tr>
                      <th style={{ width: '35%' }}>WhoScored Player</th>
                      <th style={{ width: '35%' }}>Jugador DB</th>
                      <th style={{ width: '15%' }}>Método / Confianza</th>
                      <th style={{ width: '15%' }}>Acciones</th>
                    </tr>
                  </thead>
                  <tbody>
                    {confirmItems.map((item) => (
                      <tr key={item.whoscoredPlayerId}>
                        <td style={{ wordBreak: 'break-word' }}>
                          <strong>{item.whoscoredName}</strong> (ID: {item.whoscoredPlayerId})<br />
                          <span style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>
                            Eq: {item.teamNames?.join(', ')} | Min: {item.totalMinutes}
                          </span>
                        </td>
                        <td style={{ wordBreak: 'break-word' }}>
                          <strong>{item.playerName}</strong> (ID: {item.playerId})<br />
                          <span style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>
                            Eq: {item.playerTeam} | Pos: {item.playerPosition}
                          </span>
                        </td>
                        <td style={{ wordBreak: 'break-word' }}>
                          {item.matchMethod} <br />
                          <span style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>
                            Confianza: {(item.confidence * 100).toFixed(0)}%
                          </span>
                        </td>
                        <td>
                          <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                            <button
                              className="btn btn-primary"
                              style={{ fontSize: '12px', padding: '6px 12px' }}
                              disabled={actionLoading || busy}
                              onClick={() => handleConfirmLink(String(item.whoscoredPlayerId))}
                            >
                              Confirmar
                            </button>
                            <button
                              className="btn btn-danger"
                              style={{ fontSize: '12px', padding: '6px 12px' }}
                              disabled={actionLoading || busy}
                              onClick={() => handleUnlink(String(item.whoscoredPlayerId))}
                            >
                              Desvincular
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <Pagination currentPage={confirmPage} totalPages={confirmTotalPages} onPageChange={setConfirmPage} />
            </div>
          )}
        </div>
      )}

      {/* Tab 3: Unmatched */}
      {activeTab === 'unmatched' && (
        <div>
          <div style={{ marginBottom: '12px' }}>
            <input
              className="input-field"
              placeholder="Buscar jugador sin vincular por nombre o equipo..."
              value={unmatchedSearchQuery}
              onChange={(e) => setUnmatchedSearchQuery(e.target.value)}
              style={{ width: '100%', maxWidth: '350px' }}
            />
          </div>

          {filteredUnmatchedPlayers.length === 0 ? (
            <p style={{ color: 'var(--color-text-muted)', fontStyle: 'italic' }}>No hay jugadores sin vincular que coincidan con la búsqueda</p>
          ) : (
            <div>
              <div style={{ overflowX: 'auto' }}>
                <table className="table-base" style={{ fontSize: '13px', width: '100%', tableLayout: 'fixed' }}>
                  <thead>
                    <tr>
                      <th style={{ width: '30%' }}>WhoScored ID & Nombre</th>
                      <th style={{ width: '30%' }}>Equipo / Torneo</th>
                      <th style={{ width: '20%' }}>Pos / Min</th>
                      <th style={{ width: '20%' }}>Acción</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredUnmatchedPlayers.map((p) => {
                      const isExpanded = expandedWsId === p.wsId;
                      return (
                        <React.Fragment key={p.wsId}>
                          <tr>
                            <td style={{ wordBreak: 'break-word' }}><strong>{p.name}</strong> (WS ID: {p.wsId})</td>
                            <td style={{ wordBreak: 'break-word' }}>{p.teamName} ({p.tournamentName})</td>
                            <td style={{ wordBreak: 'break-word' }}>{p.pos} | Min: {p.totalMinutes}</td>
                            <td>
                              <button
                                className="btn"
                                style={{ fontSize: '12px', padding: '6px 12px', background: '#e2e8f0', color: 'var(--color-text)' }}
                                onClick={() => handleToggleExpandUnmatched(p.wsId)}
                              >
                                {isExpanded ? 'Ocultar Candidatos' : 'Buscar Candidatos'}
                              </button>
                            </td>
                          </tr>
                          {isExpanded && (
                            <tr>
                              <td colSpan={4} style={{ background: '#f8fafc', padding: '12px' }}>
                                <div style={{ marginBottom: '10px', display: 'flex', gap: '8px', alignItems: 'center' }}>
                                  <input
                                    className="input-field"
                                    placeholder="Buscar candidato por nombre..."
                                    value={candidateSearchName}
                                    onChange={(e) => handleSearchCandidates(p.wsId, e.target.value)}
                                    style={{ fontSize: '13px', padding: '6px 10px', width: '100%', maxWidth: '300px' }}
                                  />
                                </div>
                                {candidatesData && candidatesData.candidates.length === 0 ? (
                                  <p style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>No se encontraron candidatos para este jugador.</p>
                                ) : (
                                  <table className="table-base" style={{ fontSize: '12px', background: 'white', width: '100%', tableLayout: 'fixed' }}>
                                    <thead>
                                      <tr>
                                        <th style={{ width: '30%' }}>Jugador DB</th>
                                        <th style={{ width: '25%' }}>Equipo / Liga</th>
                                        <th style={{ width: '20%' }}>Pos / Nac</th>
                                        <th style={{ width: '15%' }}>Score / Regla</th>
                                        <th style={{ width: '10%' }}>Acción</th>
                                      </tr>
                                    </thead>
                                    <tbody>
                                      {candidatesData?.candidates.map((cand) => (
                                        <tr key={cand.playerId}>
                                          <td style={{ wordBreak: 'break-word' }}><strong>{cand.name}</strong> (ID: {cand.playerId})</td>
                                          <td style={{ wordBreak: 'break-word' }}>{cand.team} / {cand.league}</td>
                                          <td style={{ wordBreak: 'break-word' }}>{cand.position} / {cand.nationality}</td>
                                          <td style={{ wordBreak: 'break-word' }}>{cand.score !== null ? cand.score.toFixed(2) : '-'} ({cand.rule})</td>
                                          <td>
                                            <button
                                              className="btn btn-primary"
                                              style={{ fontSize: '12px', padding: '6px 12px' }}
                                              disabled={actionLoading || busy}
                                              onClick={() => handleLinkManually(String(p.wsId), cand.playerId)}
                                            >
                                              Vincular
                                            </button>
                                          </td>
                                        </tr>
                                      ))}
                                    </tbody>
                                  </table>
                                )}
                              </td>
                            </tr>
                          )}
                        </React.Fragment>
                      );
                    })}
                  </tbody>
                </table>
              </div>
              <Pagination currentPage={unmatchedPage} totalPages={unmatchedTotalPages} onPageChange={setUnmatchedPage} />
            </div>
          )}
        </div>
      )}
    </div>
  );
};
