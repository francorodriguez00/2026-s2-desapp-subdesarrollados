import api from './axiosConfig';
import type { WeeklyTrends, MarketMovers } from '../types/home';

export const getWeeklyTrends = async () => {
  const { data } = await api.get<WeeklyTrends>('/home/trends');
  return data;
};

export const getMarketMovers = async () => {
  const { data } = await api.get<MarketMovers>('/home/market');
  return data;
};
