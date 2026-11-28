export type JobType = 'PLAYERS_SYNC' | 'FOOTBALL_DATA' | 'WHOSCORED' | 'WHOSCORED_IMPORT' | 'RECALCULATE' | 'RELINK';
export type JobStepType = 'FOOTBALL_DATA' | 'WHOSCORED_SCRAPING' | 'CACHE_REPLACE' | 'WHOSCORED_IMPORT' | 'RECALCULATE' | 'RELINK';
export type JobStatus = 'PENDING' | 'RUNNING' | 'SUCCESS' | 'SUCCESS_WITH_WARNINGS' | 'FAILED' | 'SKIPPED';

export interface JobStep {
  type: JobStepType;
  description: string;
  status: JobStatus;
  detail: string | null;
  startedAt: string | null;
  finishedAt: string | null;
}

export interface AdminJob {
  id: string;
  type: JobType;
  description: string;
  status: JobStatus;
  startedAt: string;
  finishedAt: string | null;
  steps: JobStep[];
}

export interface AdminJobsStatus {
  current: AdminJob | null;
  lastByType: AdminJob[];
}

export interface StrategyConfig {
  id: number;
  strategyCode: string;
  version: number;
  active: boolean;
  createdAt: string;
}

export interface PlayerLinkSummary {
  players: number;
  playersWithLink: number;
  playersWithoutLink: number;
  wsPlayersTotal: number;
  wsPlayersLinked: number;
  wsPlayersUnlinked: number;
  pendingReviews: number;
  linksToConfirm: number;
}

export interface Paged<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ReviewCandidate {
  playerId: number;
  name: string;
  team: string;
  position: string;
  league: string;
  nationality: string;
  score: number;
  reason: string;
  linkedToWhoscoredId: string | null;
}

export interface ReviewItemGroup {
  whoscoredPlayerId: number;
  name: string;
  teamNames: string[];
  tournamentName: string;
  positionText: string;
  age: number | null;
  height: number | null;
  weight: number | null;
  totalMinutes: number;
  candidates: ReviewCandidate[];
}

export interface ToConfirmItem {
  whoscoredPlayerId: number;
  whoscoredName: string;
  teamNames: string[];
  age: number | null;
  height: number | null;
  weight: number | null;
  totalMinutes: number;
  playerId: number;
  playerName: string;
  playerTeam: string;
  playerPosition: string;
  matchMethod: string;
  confidence: number;
  createdAt: string;
}

export interface UnmatchedPlayer {
  wsId: number;
  name: string;
  teamName: string;
  tournamentName: string;
  pos: string;
  totalMinutes: number;
}

export interface WhoscoredRow {
  teamName: string;
  tournamentName: string;
  seasonName: string;
  minsPlayed: number;
}

export interface WhoscoredPlayerSummary {
  whoscoredPlayerId: number;
  name: string;
  teamNames: string[];
  tournamentName: string;
  positionText: string;
  age: number | null;
  height: number | null;
  weight: number | null;
  totalMinutes: number;
  rows: WhoscoredRow[];
}

export interface UnmatchedCandidate {
  playerId: number;
  name: string;
  team: string;
  position: string;
  league: string;
  nationality: string;
  score: number | null;
  rule: string;
}

export interface UnmatchedCandidatesResponse {
  player: WhoscoredPlayerSummary;
  candidates: UnmatchedCandidate[];
}

export interface LinkActionResult {
  externalId: string;
  action: string;
  playerId: number | null;
  previousPlayerId: number | null;
  rowsUpdated: number;
}
