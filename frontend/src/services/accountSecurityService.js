import api, { authApi } from './api'

export const verifyEmail = async (token) => {

  const { data } = await authApi.post(
    '/auth/verify-email',
    { token }
  )

  return data
}

export const resendVerification = async (email) => {

  const { data } = await authApi.post(
    '/auth/resend-verification',
    { email }
  )

  return data
}

export const forgotPassword = async (email) => {

  const { data } = await authApi.post(
    '/auth/forgot-password',
    { email }
  )

  return data
}

export const resetPassword = async (
  token,
  newPassword
) => {

  const { data } = await authApi.post(
    '/auth/reset-password',
    { token, newPassword }
  )

  return data
}

export const changePassword = async (
  currentPassword,
  newPassword
) => {

  const { data } = await api.post(
    '/auth/change-password',
    { currentPassword, newPassword }
  )

  return data
}