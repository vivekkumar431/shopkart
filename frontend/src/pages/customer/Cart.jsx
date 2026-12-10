import { useDispatch, useSelector } from 'react-redux'
import { Link, useNavigate } from 'react-router-dom'
import toast from 'react-hot-toast'

import {
  changeCart,
  loadCart,
} from '../../features/cart/cartSlice'

import CartItem from '../../components/customer/CartItem'
import OrderSummary from '../../components/customer/OrderSummary'

import Loader from '../../components/common/Loader'
import EmptyState from '../../components/common/EmptyState'
import ErrorState from '../../components/common/ErrorState'

export default function Cart() {

  const dispatch = useDispatch()
  const navigate = useNavigate()

  const { items, loading, error } = useSelector(
    state => state.cart
  )

  const { isAuthenticated, user } = useSelector(
    state => state.auth
  )

  const subtotal = items.reduce(
    (sum, item) =>
      sum + Number(item.unit_price) * item.quantity,
    0
  )

  const invalid = items.some(item =>
    !Number(item.purchasable) ||
    item.quantity > item.available_stock
  )

  const change = async (type, variantId, quantity) => {

    try {

      await dispatch(changeCart({
        type,
        variantId: Number(variantId),
        quantity,
      })).unwrap()

    } catch (error) {

      toast.error(String(error))
    }
  }

  const checkout = () => {

    if (!isAuthenticated) {

      navigate('/login')
      return
    }

    if (!user?.roles?.includes('ROLE_CUSTOMER')) {

      toast.error('Customer account required')
      return
    }

    navigate('/checkout')
  }

  if (loading && !items.length) {
    return <Loader message="Loading your cart..." />
  }

  if (error && !items.length) {

    return (
      <ErrorState
        message={error}
        onRetry={() => dispatch(loadCart())}
      />
    )
  }

  if (!items.length) {

    return (
      <EmptyState
        title="Your cart is empty"
        message="Explore our products and start shopping."
      />
    )
  }

  return (

    <div className="page-container py-10">

      <h1 className="section-title mb-8">
        Shopping Cart
      </h1>

      <div className="grid lg:grid-cols-[1fr_340px]
        gap-8 items-start">

        <section className="space-y-4">

          {items.map(item => (

            <CartItem
              key={item.variant_id}
              item={item}
              loading={loading}
              onUpdate={quantity => change(
                'update', item.variant_id, quantity
              )}
              onRemove={() => change(
                'remove', item.variant_id
              )}
            />

          ))}

          <Link
            to="/products"
            className="text-blue-600 inline-block"
          >
            Continue Shopping
          </Link>

        </section>

        <OrderSummary subtotal={subtotal}>

          <button
            disabled={loading || invalid}
            onClick={checkout}
            className="btn-primary w-full"
          >

            {isAuthenticated
              ? 'Proceed to Checkout'
              : 'Login to Checkout'}

          </button>

        </OrderSummary>

      </div>

    </div>
  )
}