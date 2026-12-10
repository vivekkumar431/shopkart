import {
  createSlice,
  createAsyncThunk,
} from '@reduxjs/toolkit'

import { productService } from '../../services/productService'
import { getErrorMessage } from '../../utils/formatters'

export const fetchProducts = createAsyncThunk(

  'product/fetchProducts',

  async (params, { signal, rejectWithValue }) => {

    try {

      return await productService.getProducts(
        params,
        signal
      )

    } catch (error) {

      return rejectWithValue(getErrorMessage(error))
    }
  }
)

export const fetchCatalog = createAsyncThunk(

  'product/fetchCatalog',

  async (_, { rejectWithValue }) => {

    try {

      const [categories, brands] = await Promise.all([
        productService.getCategories(),
        productService.getBrands(),
      ])

      return { categories, brands }

    } catch (error) {

      return rejectWithValue(getErrorMessage(error))
    }
  }
)

export const fetchFeaturedProducts = createAsyncThunk(

  'product/fetchFeaturedProducts',

  async (_, { rejectWithValue }) => {

    try {

      return await productService.getFeaturedProducts()

    } catch (error) {

      return rejectWithValue(getErrorMessage(error))
    }
  }
)

const initialState = {

  products: [],
  featuredProducts: [],
  categories: [],
  brands: [],

  page: 0,
  totalPages: 0,
  totalElements: 0,

  loading: false,
  featuredLoading: false,
  catalogLoading: false,

  error: null,
  featuredError: null,
  catalogError: null,

  currentRequestId: null,
}

const productSlice = createSlice({

  name: 'product',

  initialState,

  reducers: {},

  extraReducers: (builder) => {

    builder

      .addCase(fetchProducts.pending, (state, action) => {

        state.loading = true
        state.error = null
        state.currentRequestId = action.meta.requestId
      })

      .addCase(fetchProducts.fulfilled, (state, action) => {

        if (
          state.currentRequestId !== action.meta.requestId
        ) return

        state.loading = false

        state.products = action.payload.content
        state.page = action.payload.page
        state.totalPages = action.payload.totalPages
        state.totalElements = action.payload.totalElements

        state.currentRequestId = null
      })

      .addCase(fetchProducts.rejected, (state, action) => {

        if (
          state.currentRequestId !== action.meta.requestId
        ) return

        state.loading = false
        state.currentRequestId = null

        if (!action.meta.aborted) {

          state.error = action.payload
            || 'Unable to load products'
        }
      })

      .addCase(fetchCatalog.pending, (state) => {

        state.catalogLoading = true
        state.catalogError = null
      })

      .addCase(fetchCatalog.fulfilled, (state, action) => {

        state.catalogLoading = false
        state.categories = action.payload.categories
        state.brands = action.payload.brands
      })

      .addCase(fetchCatalog.rejected, (state, action) => {

        state.catalogLoading = false
        state.catalogError = action.payload
      })

      .addCase(fetchFeaturedProducts.pending, (state) => {

        state.featuredLoading = true
        state.featuredError = null
      })

      .addCase(
        fetchFeaturedProducts.fulfilled,
        (state, action) => {

          state.featuredLoading = false
          state.featuredProducts = action.payload
        }
      )

      .addCase(
        fetchFeaturedProducts.rejected,
        (state, action) => {

          state.featuredLoading = false
          state.featuredError = action.payload
        }
      )
  },
})

export default productSlice.reducer