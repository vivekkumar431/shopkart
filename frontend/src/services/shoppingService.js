import api from './api'

export const shoppingService = {

  getCart: async () =>
    (await api.get('/cart')).data,

  addCart: async (variantId, quantity) =>
    (await api.post('/cart/items', {
      variantId,
      quantity,
    })).data,

  updateCart: async (variantId, quantity) =>
    (await api.put(`/cart/items/${variantId}`, {
      quantity,
    })).data,

  removeCart: async variantId =>
    (await api.delete(
      `/cart/items/${variantId}`
    )).data,

  mergeCart: async payload =>
    (await api.post('/cart/merge', payload)).data,

  guestQuote: async items =>
    (await api.post('/cart/guest/quote', {
      items,
    })).data,

  getWishlist: async () =>
    (await api.get('/wishlist')).data,

  addWishlist: async productId =>
    (await api.put(
      `/wishlist/${productId}`
    )).data,

  removeWishlist: async productId =>
    (await api.delete(
      `/wishlist/${productId}`
    )).data,

  getAddresses: async () =>
    (await api.get('/addresses')).data,

  saveAddress: async (data, id) => {

    const response = id
      ? await api.put(`/addresses/${id}`, data)
      : await api.post('/addresses', data)

    return response.data
  },

  deleteAddress: async id =>
    (await api.delete(`/addresses/${id}`)).data,

  checkoutQuote: async data =>
    (await api.post('/checkout/quote', data)).data,

  reserveCheckout: async data =>
    (await api.post('/checkout/reserve', data)).data,

  cancelCheckout: async id =>
    api.delete(`/checkout/${id}`),
}