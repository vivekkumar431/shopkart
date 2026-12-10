import axios from 'axios'

import { store } from '../store/store'

import {
  setCredentials,
  clearCredentials,
} from '../features/auth/authSlice'

const baseURL =
  import.meta.env.VITE_API_BASE_URL ||
  'http://localhost:8080/api/v1'

const options = {
  baseURL,
  timeout: 10000,
  withCredentials: true,

  headers: {
    'Content-Type': 'application/json',
    'X-ShopKart-Request': '1',
  },
}

export const authApi = axios.create(options)

const api = axios.create(options)

let refreshPromise = null

export const refreshSession = () => {
  if (!refreshPromise) {
    refreshPromise = authApi
      .post('/auth/refresh')
      .then(({ data }) => {
        store.dispatch(setCredentials(data))
        return data
      })
      .catch((error) => {
        store.dispatch(clearCredentials())
        throw error
      })
      .finally(() => {
        refreshPromise = null
      })
  }

  return refreshPromise
}

api.interceptors.request.use((config) => {
  const token = store.getState().auth.accessToken

  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }

  return config
})

api.interceptors.response.use(
  (response) => response,

  async (error) => {
    const originalRequest = error.config

    if (
      error.response?.status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      store.getState().auth.isAuthenticated
    ) {
      originalRequest._retry = true

      try {
        const data = await refreshSession()

        originalRequest.headers.Authorization =
          `Bearer ${data.accessToken}`

        return api(originalRequest)
      } catch (refreshError) {
        return Promise.reject(refreshError)
      }
    }

    return Promise.reject(error)
  }
)

export default api