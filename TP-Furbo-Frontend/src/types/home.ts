export interface TrendItem {
  playerId: number;
  name: string;
  team: string;
  league: string;
  position: string;
  currentPrice: number;
  previousPrice: number;
  variationPercent: number;
  currentScore: number;
  previousScore: number;
  strategyCode: string;
  strategyVersion: number;
  referenceDate: string;
}

export interface WeeklyTrends {
  generatedAt: string;
  referenceDays: number;
  risers: TrendItem[];
  fallers: TrendItem[];
}

export interface Opportunity {
  playerId: number;
  name: string;
  team: string;
  league: string;
  currentPrice: number;
  bestAskPrice: number;
  discountPercent: number;
  availableQuantity: number;
}

export interface MostTraded {
  playerId: number;
  name: string;
  team: string;
  league: string;
  trades: number;
  tokensTraded: number;
  volume: number;
  currentPrice: number;
}

export interface MarketMovers {
  generatedAt: string;
  discountThresholdPercent: number;
  periodDays: number;
  opportunities: Opportunity[];
  mostTraded: MostTraded[];
}
