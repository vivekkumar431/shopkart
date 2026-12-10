import { createSlice } from '@reduxjs/toolkit'

const initialState = {

  checkoutId: null,
  method: 'RAZORPAY',
  status: 'IDLE',
  order: null,
  error: null,
}

const paymentSlice = createSlice({

  name: 'payment',

  initialState,

  reducers: {

    setCheckoutId: (state, action) => {

      state.checkoutId = action.payload
    },

    setPaymentMethod: (state, action) => {

      state.method = action.payload
    },

    setPaymentStatus: (state, action) => {

      state.status = action.payload
      state.error = null
    },

    setPaymentError: (state, action) => {

      state.error = action.payload
      state.status = 'ERROR'
    },

    setConfirmedOrder: (state, action) => {

      state.order = action.payload
      state.status = 'CONFIRMED'
      state.error = null
    },

    clearPayment: () => ({ ...initialState }),
  },
})

export const {

  setCheckoutId,
  setPaymentMethod,
  setPaymentStatus,
  setPaymentError,
  setConfirmedOrder,
  clearPayment,

} = paymentSlice.actions

export default paymentSlice.reducer