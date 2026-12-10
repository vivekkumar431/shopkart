import api from './api'

const base = '/admin'

export const catalog = {

  categories: async () =>
    (await api.get(`${base}/categories`)).data,

  saveCategory: async (id, body) =>
    (await (
      id
        ? api.put(`${base}/categories/${id}`, body)
        : api.post(`${base}/categories`, body)
    )).data,

  brands: async () =>
    (await api.get(`${base}/brands`)).data,

  saveBrand: async (id, body) =>
    (await (
      id
        ? api.put(`${base}/brands/${id}`, body)
        : api.post(`${base}/brands`, body)
    )).data,

  products: async (params) =>
    (await api.get(`${base}/products`, { params })).data,

  product: async (id) =>
    (await api.get(`${base}/products/${id}`)).data,

  saveProduct: async (id, body) =>
    (await (
      id
        ? api.put(`${base}/products/${id}`, body)
        : api.post(`${base}/products`, body)
    )).data,

  archiveProduct: async (id) =>
    (await api.delete(`${base}/products/${id}`)).data,

  saveVariant: async (productId, variantId, body) =>
    (await (
      variantId
        ? api.put(
            `${base}/products/${productId}/variants/${variantId}`,
            body
          )
        : api.post(
            `${base}/products/${productId}/variants`,
            body
          )
    )).data,

  uploadImage: async (productId, file) => {

    const form = new FormData()

    form.append('file', file)

    return (
      await api.post(
        `${base}/products/${productId}/images`,
        form,
        {
          headers: {
            'Content-Type': undefined,
          },
        }
      )
    ).data
  },

  deleteImage: async (productId, imageId) =>
    (await api.delete(
      `${base}/products/${productId}/images/${imageId}`
    )).data,

  inventory: async (lowStock = false) =>
    (await api.get(`${base}/inventory`, {
      params: { lowStock },
    })).data,

  adjustStock: async (variantId, body) =>
    (await api.post(
      `${base}/inventory/${variantId}/adjust`,
      body
    )).data,

  stockHistory: async (variantId) =>
    (await api.get(
      `${base}/inventory/${variantId}/history`
    )).data,
}

export const publicProducts = async (params) =>
  (await api.get('/products', { params })).data

export const publicProduct = async (id) =>
  (await api.get(`/products/${id}`)).data