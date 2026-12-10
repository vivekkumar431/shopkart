import api from './api'

export const productService = {

  getProducts: async (params = {}, signal) => {

    const response = await api.get('/products', {
      params,
      signal,
    })

    return response.data
  },

  getProduct: async (id, signal) => {

    const response = await api.get(
      `/products/${id}`,
      { signal }
    )

    return response.data
  },

  getCategories: async () => {

    const response = await api.get('/categories')

    return response.data
  },

  getBrands: async () => {

    const response = await api.get('/brands')

    return response.data
  },

  getFeaturedProducts: async () => {

    const response = await api.get('/products', {
      params: {
        featured: true,
        page: 0,
        size: 8,
      },
    })

    return response.data.content
  },
}