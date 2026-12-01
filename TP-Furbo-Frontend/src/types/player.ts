export interface Player {
  id: number;
  name: string;
  position: string;
  team: string;
  nationality: string;
  league: string;
  price: number;
  previousPrice?: number | null;
  variationPercent?: number | null;
}

export interface RankingItem {
  rank: number;
  playerId: number;
  name: string;
  team: string;
  league: string;
  position: string;
  price: number;
  previousPrice: number | null;
  variationPercent: number | null;
}

export interface PlayerQuote {
  calculatedAt: string;
  price: number;
  score: number;
  strategyCode: string;
  strategyVersion: number;
  trigger: string;
}

export interface PlayerStats {
  seasonName: string | null;
  teamName: string | null;
  tournamentName: string | null;
  positionText: string | null;
  age: number | null;
  height: number | null;
  weight: number | null;
  apps: number | null;
  subOn: number | null;
  minsPlayed: number | null;
  rating: number | null;
  goals: number | null;
  assists: number | null;
  manOfTheMatch: number | null;
  shotsPerGame: number | null;
  dribbleWonPerGame: number | null;
  keyPassPerGame: number | null;
  totalPassesPerGame: number | null;
  passSuccess: number | null;
  accurateCrossesPerGame: number | null;
  accurateLongPassPerGame: number | null;
  accurateThroughBallPerGame: number | null;
  tacklePerGame: number | null;
  interceptionPerGame: number | null;
  clearancePerGame: number | null;
  aerialWonPerGame: number | null;
  outfielderBlockPerGame: number | null;
  yellowCards: number | null;
  redCards: number | null;
  foulsPerGame: number | null;
  foulGivenPerGame: number | null;
  dispossessedPerGame: number | null;
  turnoverPerGame: number | null;
  wasDribbledPerGame: number | null;
  updatedAt: string | null;
}
