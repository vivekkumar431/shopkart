import { useEffect } from 'react'
import { useDispatch, useSelector } from 'react-redux'

import {
  clearCart,
  loadCart,
} from '../features/cart/cartSlice'

import {
  clearWishlist,
  loadWishlist,
} from '../features/wishlist/wishlistSlice'

export default function useShoppingSync() {

  const dispatch = useDispatch()

  const {
    initialized,
    isAuthenticated,
    user,
  } = useSelector(state => state.auth)

  const customer = isAuthenticated &&
    user?.roles?.includes('ROLE_CUSTOMER')

  const userId = user?.id

  useEffect(() => {

    if (!initialized) return

    dispatch(clearCart())
    dispatch(clearWishlist())

    const cartRequest = dispatch(loadCart())

    const wishlistRequest = customer
      ? dispatch(loadWishlist())
      : null

    return () => {

      cartRequest.abort()
      wishlistRequest?.abort()
    }

  }, [dispatch, initialized, customer, userId])
}