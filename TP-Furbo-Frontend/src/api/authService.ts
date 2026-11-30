import api from './axiosConfig';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  name?: string;
  email?: string;
  isSuperuser?: boolean;
}

export const login = async (credentials: LoginRequest): Promise<LoginResponse> => {
  const { data } = await api.post<LoginResponse>('/auth/login', credentials);
  sessionStorage.setItem('token', data.token);
  if (data.name) sessionStorage.setItem('name', data.name);
  if (data.email) sessionStorage.setItem('email', data.email);
  sessionStorage.setItem('isSuperuser', String(data.isSuperuser === true));
  return data;
};

export const register = async (userData: unknown) => {
  return await api.post('/auth/register', userData);
};

export const logout = () => {
  sessionStorage.removeItem('token');
  sessionStorage.removeItem('name');
  sessionStorage.removeItem('email');
  sessionStorage.removeItem('isSuperuser');
  window.location.href = '/login';
};

export const isSuperuser = (): boolean => sessionStorage.getItem('isSuperuser') === 'true';
