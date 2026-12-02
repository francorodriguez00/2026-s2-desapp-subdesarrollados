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

export interface EndpointMetric {
  method: string;
  uri: string;
  requests: number;
  errors: number;
  errorRate: number;
  avgLatencyMs: number | null;
  p95LatencyMs: number | null;
}

export interface TechnicalMetrics {
  totalRequests: number;
  clientErrors: number;
  serverErrors: number;
  clientErrorRate: number;
  serverErrorRate: number;
  avgLatencyMs: number | null;
  p95LatencyMs: number | null;
  maxLatencyMs: number | null;
  slowestEndpoints: EndpointMetric[];
  topErrorEndpoints: EndpointMetric[];
}

export interface UsersMetrics {
  registeredUsers: number;
  usersWithPositions: number;
  depositsCount: number;
  depositsTotal: number;
}

export interface TopTradedPlayer {
  playerId: number;
  name: string;
  team: string;
  trades: number;
  tokensTraded: number;
  volume: number;
}

export interface MarketMetrics {
  periodDays: number;
  tradesTotal: number;
  volumeTotal: number;
  tradesInPeriod: number;
  volumeInPeriod: number;
  openBuyOrders: number;
  openSellOrders: number;
  topTradedPlayers: TopTradedPlayer[];
}

export interface TokensMetrics {
  players: number;
  tokensIssued: number;
  tokensSuperuser: number;
  tokensUsers: number;
  usersSharePercent: number;
}

export interface QuotesMetrics {
  activeStrategyCode: string | null;
  activeStrategyVersion: number | null;
  lastCalculatedAt: string | null;
  quotesTotal: number;
  playersQuoted: number;
  playersWithoutQuote: number;
}

export interface CacheMetrics {
  name: string;
  hits: number;
  misses: number;
  hitRatePercent: number;
  evictions: number;
  size: number;
  snapshotBuiltAt: string | null;
}

export interface BusinessMetrics {
  users: UsersMetrics;
  market: MarketMetrics;
  tokens: TokensMetrics;
  quotes: QuotesMetrics;
}

export interface AdminMetrics {
  generatedAt: string;
  startedAt: string;
  uptimeSeconds: number;
  technical: TechnicalMetrics;
  business: BusinessMetrics;
  caches: CacheMetrics[];
}
