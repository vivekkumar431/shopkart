
import api from './api'

export const getHealthStatus = async (signal) => {

  const response = await api.get('/health', {
    signal,
  })

  return response.data
}
