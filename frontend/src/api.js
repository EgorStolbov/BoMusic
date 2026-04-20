import axios from 'axios'
import router from './router'

const api = axios.create({
  baseURL: '/api',
  headers: {
    'Content-Type': 'application/json'
  }
})

let isRefreshing = false
let refreshSubscribers = []

const onRefreshed = (tokens) => {
  refreshSubscribers.forEach(callback => callback(tokens))
  refreshSubscribers = []
}

const addRefreshSubscriber = (callback) => {
  refreshSubscribers.push(callback)
}

const saveTokens = (accessToken, refreshToken) => {
  localStorage.setItem('token', accessToken)
  localStorage.setItem('refreshToken', refreshToken)
}

const clearTokens = () => {
  localStorage.removeItem('token')
  localStorage.removeItem('refreshToken')
  localStorage.removeItem('userId')
  localStorage.removeItem('username')
}

const refreshTokenFn = async () => {
  const refreshToken = localStorage.getItem('refreshToken')
  if (!refreshToken) {
    throw new Error('No refresh token')
  }

  const response = await axios.post('/api/auth/refresh', { refreshToken })
  const data = response.data

  if (data.accessToken && data.refreshToken) {
    saveTokens(data.accessToken, data.refreshToken)
    if (data.userId) localStorage.setItem('userId', data.userId)
    if (data.username) localStorage.setItem('username', data.username)
    return data
  }

  throw new Error('Refresh failed')
}

// Проверка: истёк ли JWT токен (с запасом 30 секунд)
const isTokenExpired = (token) => {
  if (!token) return true
  try {
    const payload = JSON.parse(atob(token.split('.')[1]))
    const expiration = payload.exp * 1000 // переводим секунды в миллисекунды
    const now = Date.now()
    const bufferMs = 30_000 // 30 секунд запаса
    return (expiration - now) <= bufferMs
  } catch {
    return true // если не смогли распарсить — считаем истёкшим
  }
}

// Публичная обёртка для refresh токена
const refreshAuthToken = async () => {
  return await refreshTokenFn()
}

// Request interceptor — attach access token
api.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// Response interceptor — handle 401/403 with auto-refresh
api.interceptors.response.use(
  response => response,
  async (error) => {
    const originalRequest = error.config

    // Don't retry on auth endpoints
    if (originalRequest.url?.includes('/auth/login') ||
        originalRequest.url?.includes('/auth/register') ||
        originalRequest.url?.includes('/auth/refresh')) {
      return Promise.reject(error)
    }

    if ((error.response?.status === 401 || error.response?.status === 403) && !originalRequest._retry) {
      if (isRefreshing) {
        // Wait for another refresh to complete
        return new Promise((resolve, reject) => {
          addRefreshSubscriber((tokens) => {
            originalRequest.headers.Authorization = `Bearer ${tokens.accessToken}`
            resolve(api(originalRequest))
          })
          // Safety: reject after timeout if refresh never completes
          setTimeout(() => reject(new Error('Refresh timeout')), 10000)
        })
      }

      originalRequest._retry = true
      isRefreshing = true

      try {
        const tokens = await refreshTokenFn()
        isRefreshing = false
        onRefreshed(tokens)

        originalRequest.headers.Authorization = `Bearer ${tokens.accessToken}`
        return api(originalRequest)
      } catch (refreshError) {
        isRefreshing = false
        clearTokens()
        window.dispatchEvent(new Event('auth-change'))
        window.dispatchEvent(new Event('player-reset'))

        if (!['/login', '/register'].includes(router.currentRoute.value.path)) {
          router.push('/login')
        }

        return Promise.reject(refreshError)
      }
    }

    return Promise.reject(error)
  }
)

export const auth = {
  login: (credentials) => api.post('/auth/login', credentials),
  register: (data) => api.post('/auth/register', data),
  logout: () => api.post('/auth/logout'),
  checkAdmin: (userId) => api.get(`/admin/check/${userId}`),
}

export const playlists = {
  getAll: () => api.get('/playlists'),
  getById: (id) => api.get(`/playlists/${id}`),
  create: (data) => api.post('/playlists', data),
  update: (id, data) => api.put(`/playlists/${id}`, data),
  delete: (id) => api.delete(`/playlists/${id}`),
  addTrack: (playlistId, trackId) => api.post(`/playlists/${playlistId}/tracks/${trackId}`),
  removeTrack: (playlistId, trackId) => api.delete(`/playlists/${playlistId}/tracks/${trackId}`),
  toggleFavorite: (trackId) => api.post(`/playlists/favorites/${trackId}`),
  checkFavorite: (trackId) => api.get(`/playlists/favorites/check/${trackId}`),
  getFavorites: () => api.get('/playlists/favorites'),
}

export const tracks = {
  getAll: () => api.get('/tracks/public'),
  getPaginated: (page = 0, size = 30) => api.get(`/tracks/paginated?page=${page}&size=${size}`),
  getAllSorted: () => api.get('/tracks/sorted'),
  search: (query, page = 0, size = 20) => api.get(`/tracks/search?query=${encodeURIComponent(query)}&page=${page}&size=${size}`),
  getById: (id) => api.get(`/tracks/${id}`),
  stream: (id) => `/api/tracks/${id}/stream`,
  upload: (formData) => api.post('/tracks/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  }),
  getRecommendations: () => api.get('/tracks/recommendations'),
  getRecommendationsMore: (excludeTrackIds) => api.post('/tracks/recommendations', { excludeTrackIds }),
  registerPlay: (id) => api.post(`/tracks/${id}/play`),
  getFavoriteArtists: () => api.get('/tracks/favorite-artists'),
}

export const artists = {
  getAll: () => api.get('/artists/public'),
  search: (query) => api.get(`/artists/public/search?query=${encodeURIComponent(query)}`),
  getById: (id) => api.get(`/artists/public/${id}`),
  getByName: (name) => api.get(`/artists/public/by-name?name=${encodeURIComponent(name)}`),
  create: (data) => api.post('/artists', data),
  update: (id, data) => api.put(`/artists/${id}`, data),
  delete: (id) => api.delete(`/artists/${id}`),
}

export const albums = {
  getById: (id) => api.get(`/albums/public/${id}`),
}

export { saveTokens, clearTokens, isTokenExpired, refreshAuthToken }
export default api
