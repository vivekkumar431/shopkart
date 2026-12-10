import api, { authApi } from './api'

export const registerUser = async (data) => {
  const response = await authApi.post(
    '/auth/register',
    data
  )

  return response.data
}

export const loginUser = async (data, admin = false) => {
  const endpoint = admin
    ? '/auth/admin/login'
    : '/auth/login'

  const response = await authApi.post(endpoint, data)

  return response.data
}

export const logoutUser = async () => {
  await authApi.post('/auth/logout')
}

export const getCurrentUser = async () => {
  const response = await api.get('/users/me')

  return response.data
}