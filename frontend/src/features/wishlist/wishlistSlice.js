import {
  createSlice,
  createAsyncThunk,
} from '@reduxjs/toolkit'

import { shoppingService } from '../../services/shoppingService'
import { getErrorMessage } from '../../utils/formatters'

export const loadWishlist = createAsyncThunk(

  'wishlist/load',

  async (_, { rejectWithValue }) => {

    try {

      return await shoppingService.getWishlist()

    } catch (error) {

      return rejectWithValue(getErrorMessage(error))
    }
  }
)

export const changeWishlist = createAsyncThunk(

  'wishlist/change',

  async (
    { productId, remove },
    { rejectWithValue }
  ) => {

    try {

      return remove

        ? await shoppingService.removeWishlist(productId)

        : await shoppingService.addWishlist(productId)

    } catch (error) {

      return rejectWithValue(getErrorMessage(error))
    }
  },

  {
    condition: (_, { getState }) =>
      !getState().wishlist.loading,
  }
)

const wishlistSlice = createSlice({

  name: 'wishlist',

  initialState: {
    items: [],
    loading: false,
    error: null,
    requestId: null,
  },

  reducers: {

    clearWishlist: state => {

      state.items = []
      state.loading = false
      state.error = null
      state.requestId = null
    },
  },

  extraReducers: builder => {

    for (const thunk of [
      loadWishlist,
      changeWishlist,
    ]) {

      builder

        .addCase(thunk.pending, (state, action) => {

          state.loading = true
          state.error = null
          state.requestId = action.meta.requestId
        })

        .addCase(thunk.fulfilled, (state, action) => {

          if (
            state.requestId !== action.meta.requestId
          ) return

          state.items = action.payload
          state.loading = false
          state.requestId = null
        })

        .addCase(thunk.rejected, (state, action) => {

          if (
            state.requestId !== action.meta.requestId
          ) return

          state.loading = false
          state.error = action.payload
          state.requestId = null
        })
    }
  },
})

export const {
  clearWishlist,
} = wishlistSlice.actions

export default wishlistSlice.reducer