import axios from 'axios';

const api = axios.create({
  baseURL: 'http://localhost:8080/api',
});

let isRefreshing = false;
let failedQueue: any[] = [];

const processQueue = (error: any, token: null | string = null) => {
  failedQueue.forEach(prom => {
    if (error) {
      prom.reject(error);
    } else {
      prom.resolve(token);
    }
  });
  failedQueue = [];
};

api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;

    // Only 401 triggers session expiration / logout. 403 is treated as permission error.
    if (error.response?.status === 401 && !originalRequest._retry && !originalRequest.url?.includes('/auth/login') && !originalRequest.url?.includes('/auth/refresh')) {
      originalRequest._retry = true;

      const token = sessionStorage.getItem('token');
      if (token && !isRefreshing) {
        isRefreshing = true;
        try {
          const { data } = await axios.post('http://localhost:8080/api/auth/refresh', {}, {
            headers: { Authorization: `Bearer ${token}` }
          });
          const newToken = data.token;
          sessionStorage.setItem('token', newToken);
          if (data.name) sessionStorage.setItem('name', data.name);
          if (data.email) sessionStorage.setItem('email', data.email);
          sessionStorage.setItem('isSuperuser', String(data.isSuperuser === true));

          isRefreshing = false;
          processQueue(null, newToken);
          originalRequest.headers.Authorization = `Bearer ${newToken}`;
          return api(originalRequest);
        } catch (refreshError) {
          isRefreshing = false;
          processQueue(refreshError, null);
          sessionStorage.clear();
          sessionStorage.setItem('sessionError', 'Tu sesión expiró, volvé a ingresar');
          window.location.href = '/login';
          return Promise.reject(refreshError);
        }
      }

      sessionStorage.clear();
      sessionStorage.setItem('sessionError', 'Tu sesión expiró, volvé a ingresar');
      window.location.href = '/login';
    }

    return Promise.reject(error);
  }
);

export default api;
