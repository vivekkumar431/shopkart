import api from './api'

export const paymentService = {

  getCheckout: async checkoutId =>

    (await api.get(
      `/payments/checkout/${checkoutId}`
    )).data,

  createOrder: async checkoutId =>

    (await api.post(
      '/payments/create-order',
      { checkoutId }
    )).data,

  verifyPayment: async data =>

    (await api.post(
      '/payments/verify',
      data
    )).data,

  placeCod: async checkoutId =>

    (await api.post(
      '/payments/cod',
      { checkoutId }
    )).data,

  getStatus: async checkoutId =>

    (await api.get(
      `/payments/status/${checkoutId}`
    )).data,
}