import {
  createSlice,
  createAsyncThunk,
} from '@reduxjs/toolkit'

import { shoppingService } from '../../services/shoppingService'

import {
  readGuestCart,
  saveGuestCart,
  clearGuestCart,
} from '../../utils/guestCart'

import { getErrorMessage } from '../../utils/formatters'

import toast from 'react-hot-toast'

function isCustomer(state) {

  return state.auth.isAuthenticated &&
    state.auth.user?.roles?.includes('ROLE_CUSTOMER')
}

function owner(state) {

  return isCustomer(state)
    ? String(state.auth.user.id)
    : 'guest'
}

export const loadCart = createAsyncThunk(

  'cart/load',

  async (_, { getState, rejectWithValue }) => {

    const currentOwner = owner(getState())

    try {

      if (currentOwner !== 'guest') {

        const guest = readGuestCart()

        if (guest.items.length) {

          const result =
            await shoppingService.mergeCart(guest)

          clearGuestCart(guest.mergeId)

          result.warnings?.forEach(message =>
            toast(message)
          )

          return {
            owner: currentOwner,
            items: result.items,
          }
        }

        return {
          owner: currentOwner,
          items: await shoppingService.getCart(),
        }
      }

      return {
        owner: currentOwner,
        items: await shoppingService.guestQuote(
          readGuestCart().items
        ),
      }

    } catch (error) {

      return rejectWithValue(getErrorMessage(error))
    }
  }
)

export const changeCart = createAsyncThunk(

  'cart/change',

  async (
    { type, variantId, quantity },
    { getState, rejectWithValue }
  ) => {

    const currentOwner = owner(getState())

    try {

      if (currentOwner !== 'guest') {

        let items

        if (type === 'add') {

          items = await shoppingService.addCart(
            variantId, quantity
          )

        } else if (type === 'update') {

          items = await shoppingService.updateCart(
            variantId, quantity
          )

        } else {

          items = await shoppingService.removeCart(
            variantId
          )
        }

        return { owner: currentOwner, items }
      }

      const guest = readGuestCart()

      let items = [...guest.items]

      const existing = items.find(
        item => item.variantId === variantId
      )

      if (type === 'remove') {

        items = items.filter(
          item => item.variantId !== variantId
        )

      } else {

        const nextQuantity = type === 'add'
          ? (existing?.quantity || 0) + quantity
          : quantity

        if (
          !Number.isInteger(nextQuantity) ||
          nextQuantity < 1 ||
          nextQuantity > 10
        ) {
          throw new Error('Maximum quantity is 10')
        }

        items = items.filter(
          item => item.variantId !== variantId
        )

        items.push({
          variantId,
          quantity: nextQuantity,
        })
      }

      if (items.length > 100) {
        throw new Error('Cart item limit reached')
      }

      const quoted =
        await shoppingService.guestQuote(items)

      if (type !== 'remove') {

        const changed = quoted.find(
          item => Number(item.variant_id) === variantId
        )

        if (
          !changed ||
          !Number(changed.purchasable) ||
          changed.quantity > changed.available_stock
        ) {

          throw new Error(
            'Product unavailable or insufficient stock'
          )
        }
      }

      if (owner(getState()) !== currentOwner) {

        throw new Error(
          'Account changed. Please try again.'
        )
      }

      saveGuestCart(items)

      return {
        owner: currentOwner,
        items: quoted,
      }

    } catch (error) {

      return rejectWithValue(getErrorMessage(error))
    }
  },

  {
    condition: (_, { getState }) =>
      !getState().cart.loading,
  }
)

const cartSlice = createSlice({

  name: 'cart',

  initialState: {
    items: [],
    owner: null,
    loading: false,
    error: null,
    requestId: null,
  },

  reducers: {

    clearCart: state => {

      state.items = []
      state.owner = null
      state.loading = false
      state.error = null
      state.requestId = null
    },

    setCart: (state, action) => {

      state.items = action.payload
    },
  },

  extraReducers: builder => {

    for (const thunk of [loadCart, changeCart]) {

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

          state.items = action.payload.items
          state.owner = action.payload.owner
          state.loading = false
          state.requestId = null
        })

        .addCase(thunk.rejected, (state, action) => {

          if (
            state.requestId !== action.meta.requestId
          ) return

          state.loading = false
          state.error = action.payload
            || 'Unable to update cart'

          state.requestId = null
        })
    }
  },
})

export const {
  clearCart,
  setCart,
} = cartSlice.actions

export default cartSlice.reducer