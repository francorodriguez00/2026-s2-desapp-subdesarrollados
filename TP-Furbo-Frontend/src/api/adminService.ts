import api from './axiosConfig';
import type {
  AdminJobsStatus,
  AdminJob,
  StrategyConfig,
  PlayerLinkSummary,
  Paged,
  ReviewItemGroup,
  ToConfirmItem,
  UnmatchedPlayer,
  UnmatchedCandidatesResponse,
  LinkActionResult,
  AdminMetrics
} from '../types/admin';

export const getJobs = async (): Promise<AdminJobsStatus> => {
  const { data } = await api.get<AdminJobsStatus>('/admin/jobs');
  return data;
};

export const startPlayersSync = async (): Promise<AdminJob> => {
  const { data } = await api.post<AdminJob>('/admin/jobs/players-sync');
  return data;
};

export const recalculateQuotes = async (): Promise<AdminJob> => {
  const { data } = await api.post<AdminJob>('/valuation/recalculate');
  return data;
};

export const startRelink = async (): Promise<AdminJob> => {
  const { data } = await api.post<AdminJob>('/admin/player-links/relink');
  return data;
};

export const getStrategies = async (): Promise<StrategyConfig[]> => {
  const { data } = await api.get<StrategyConfig[]>('/valuation/strategies');
  return data;
};

export const activateStrategy = async (strategyCode: string, version: number): Promise<void> => {
  await api.put('/valuation/active', { strategyCode, version });
};

export const getLinkSummary = async (): Promise<PlayerLinkSummary> => {
  const { data } = await api.get<PlayerLinkSummary>('/admin/player-links/summary');
  return data;
};

export const getPendingReviews = async (page: number = 0, size: number = 10): Promise<Paged<ReviewItemGroup>> => {
  const { data } = await api.get<Paged<ReviewItemGroup>>('/admin/player-links/reviews', { params: { page, size } });
  return data;
};

export const approveReview = async (externalId: string, candidatePlayerId: number): Promise<LinkActionResult> => {
  const { data } = await api.post<LinkActionResult>(`/admin/player-links/reviews/${externalId}/approve`, { candidatePlayerId });
  return data;
};

export const rejectReview = async (externalId: string, candidatePlayerId?: number): Promise<LinkActionResult> => {
  const payload = candidatePlayerId !== undefined ? { candidatePlayerId } : {};
  const { data } = await api.post<LinkActionResult>(`/admin/player-links/reviews/${externalId}/reject`, payload);
  return data;
};

export const getLinksToConfirm = async (page: number = 0, size: number = 10): Promise<Paged<ToConfirmItem>> => {
  const { data } = await api.get<Paged<ToConfirmItem>>('/admin/player-links/links/to-confirm', { params: { page, size } });
  return data;
};

export const confirmLink = async (externalId: string): Promise<LinkActionResult> => {
  const { data } = await api.post<LinkActionResult>(`/admin/player-links/links/${externalId}/confirm`);
  return data;
};

export const unlink = async (externalId: string): Promise<LinkActionResult> => {
  const { data } = await api.delete<LinkActionResult>(`/admin/player-links/links/${externalId}`);
  return data;
};

export const getUnmatched = async (page: number = 0, size: number = 20): Promise<Paged<UnmatchedPlayer>> => {
  const { data } = await api.get<Paged<UnmatchedPlayer>>('/admin/player-links/unmatched', { params: { page, size } });
  return data;
};

export const getUnmatchedCandidates = async (whoscoredId: number, name?: string): Promise<UnmatchedCandidatesResponse> => {
  const { data } = await api.get<UnmatchedCandidatesResponse>(`/admin/player-links/unmatched/${whoscoredId}/candidates`, { params: { name } });
  return data;
};

export const linkManually = async (externalId: string, playerId: number): Promise<LinkActionResult> => {
  const { data } = await api.post<LinkActionResult>(`/admin/player-links/links/${externalId}`, { playerId });
  return data;
};

export const getMetrics = async (days: number = 7): Promise<AdminMetrics> => {
  const { data } = await api.get<AdminMetrics>('/admin/metrics', { params: { days } });
  return data;
};
