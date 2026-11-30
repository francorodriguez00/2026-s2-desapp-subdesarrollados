import api from './axiosConfig';
import type { Player, PlayerQuote, PlayerStats, RankingItem } from '../types/player';

export const getPlayers = async (params?: { name?: string; position?: string; team?: string; league?: string; date?: string; page?: number; size?: number }) => {
  const { data } = await api.get<{ content: Player[]; totalPages: number }>('/players', { params });
  return data;
};

export const getRanking = async (page = 0, size = 5, league?: string, position?: string) => {
  const { data } = await api.get<{ content: RankingItem[]; totalPages: number }>('/players/ranking', {
    params: { page, size, league, position }
  });
  return data;
};

export const getPlayerDetail = async (id: number) => {
  const { data } = await api.get<Player>(`/players/${id}`);
  return data;
};

export const getPlayerQuotes = async (id: number, from?: string, to?: string) => {
  const { data } = await api.get<PlayerQuote[]>(`/players/${id}/quotes`, { params: { from, to } });
  return data;
};

export const getPlayerStats = async (id: number) => {
  const { data } = await api.get<PlayerStats[]>(`/players/${id}/stats`);
  return data;
};
