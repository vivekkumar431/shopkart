import { useEffect, useState, useRef } from 'react'

import {
  useParams,
  useNavigate,
  Link,
} from 'react-router-dom'

import {
  useDispatch,
  useSelector,
} from 'react-redux'

import toast from 'react-hot-toast'

import { paymentService } from '../../services/paymentService'

import loadRazorpay from '../../utils/loadRazorpay'

import {
  formatPrice,
  getErrorMessage,
} from '../../utils/formatters'

import {
  setCheckoutId,
  setPaymentMethod,
  setPaymentStatus,
  setPaymentError,
  setConfirmedOrder,
  clearPayment,
} from '../../features/payment/paymentSlice'

import { loadCart } from '../../features/cart/cartSlice'

import PaymentMethods from '../../components/customer/PaymentMethods'
import Loader from '../../components/common/Loader'

export default function Payment() {

  const { checkoutId } = useParams()

  const dispatch = useDispatch()
  const navigate = useNavigate()

  const user = useSelector(
    state => state.auth.user
  )

  const { method, status, error } = useSelector(
    state => state.payment
  )

  const [checkout, setCheckout] = useState(null)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)

  const inFlight = useRef(false)

  useEffect(() => {

    let active = true

    dispatch(clearPayment())
    dispatch(setCheckoutId(checkoutId))

    paymentService.getCheckout(checkoutId)

      .then(data => {

        if (active) setCheckout(data)
      })

      .catch(error => {

        if (active) {

          dispatch(setPaymentError(
            getErrorMessage(error)
          ))
        }
      })

      .finally(() => {

        if (active) setLoading(false)
      })

    return () => {
      active = false
    }

  }, [checkoutId, dispatch])

  const finish = result => {

    if (result.status === 'CONFIRMED') {

      dispatch(setConfirmedOrder(result.order))
      dispatch(loadCart())

      navigate(
        `/order-confirmation/${checkoutId}`,
        { replace: true }
      )

    } else {

      dispatch(setPaymentStatus(result.status))
    }
  }

  const checkStatus = async () => {

    try {

      const result =
        await paymentService.getStatus(checkoutId)

      finish(result)

    } catch (error) {

      toast.error(getErrorMessage(error))
    }
  }

  const releaseButton = () => {

    inFlight.current = false
    setBusy(false)
  }

  const pay = async () => {

    if (inFlight.current) return

    inFlight.current = true
    setBusy(true)

    dispatch(setPaymentStatus('PROCESSING'))

    try {

      if (method === 'COD') {

        const result =
          await paymentService.placeCod(checkoutId)

        finish(result)
        releaseButton()

        return
      }

      const Razorpay = await loadRazorpay()

      const order =
        await paymentService.createOrder(checkoutId)

      const options = {

        key: order.keyId,

        amount: order.amount,

        currency: order.currency,

        name: 'ShopKart',

        description: 'ShopKart Order Payment',

        order_id: order.razorpayOrderId,

        prefill: {

          name: user?.fullName || '',
          email: user?.email || '',
          contact: user?.phone || '',
        },

        theme: {
          color: '#2563eb',
        },

        retry: {
          enabled: true,
        },

        handler: async response => {

          dispatch(setPaymentStatus('VERIFYING'))

          try {

            const result =
              await paymentService.verifyPayment({

                checkoutId,

                razorpayOrderId:
                  response.razorpay_order_id,

                razorpayPaymentId:
                  response.razorpay_payment_id,

                razorpaySignature:
                  response.razorpay_signature,
              })

            finish(result)

          } catch {

            dispatch(setPaymentStatus('PENDING'))

            toast(
              'Payment confirmation is pending. ' +
              'Check status before trying again.'
            )

          } finally {

            releaseButton()
          }
        },

        modal: {

          ondismiss: () => {

            dispatch(setPaymentStatus('PENDING'))

            releaseButton()
          },
        },
      }

      const gateway = new Razorpay(options)

      gateway.on('payment.failed', () => {

        dispatch(setPaymentStatus('FAILED'))

        toast.error(
          'Payment attempt failed. Retry in checkout.'
        )
      })

      gateway.open()

    } catch (error) {

      dispatch(setPaymentError(
        getErrorMessage(error)
      ))

      releaseButton()
    }
  }

  if (loading) return <Loader />

  if (!checkout) {

    return (

      <div className="page-container py-10">

        <p className="text-red-600">
          {error || 'Checkout unavailable'}
        </p>

        <Link to="/cart">Return to Cart</Link>

      </div>
    )
  }

  const uncertain = [

    'PENDING',
    'VERIFYING',
    'CREATION_UNKNOWN',
    'REVIEW_REQUIRED',
    'CREATING',

  ].includes(status)

  return (

    <div className="page-container py-10">

      <h1 className="section-title mb-8">
        Secure Payment
      </h1>

      <div className="grid lg:grid-cols-[1fr_360px]
        gap-8 items-start">

        <PaymentMethods
          method={method}
          disabled={busy || uncertain}
          onChange={value =>
            dispatch(setPaymentMethod(value))
          }
        />

        <aside className="border rounded-xl
          bg-white p-6 space-y-5">

          <h2 className="text-xl font-bold">
            Payment Summary
          </h2>

          <div className="flex justify-between">
            <span>Subtotal</span>
            <span>
              {formatPrice(checkout.subtotal)}
            </span>
          </div>

          <div className="flex justify-between">
            <span>Discount</span>
            <span className="text-green-600">
              -{formatPrice(checkout.discount)}
            </span>
          </div>

          <div className="flex justify-between">
            <span>GST included</span>
            <span>
              {formatPrice(checkout.gst_amount)}
            </span>
          </div>

          <div className="flex justify-between">
            <span>Shipping</span>
            <span>
              {formatPrice(checkout.shipping_charge)}
            </span>
          </div>

          <div className="border-t pt-4 flex
            justify-between font-bold text-xl">

            <span>Total</span>

            <span>
              {formatPrice(checkout.total_amount)}
            </span>

          </div>

          {error && (

            <p className="text-red-600 text-sm">
              {error}
            </p>

          )}

          {uncertain && (

            <div className="bg-amber-50
              text-amber-800 p-3 rounded-lg text-sm">

              Payment status: {status}.
              Do not make another payment until
              the existing transaction is checked.

            </div>

          )}

          <button

            disabled={
              busy ||
              uncertain ||
              checkout.status !== 'RESERVED'
            }

            onClick={pay}

            className="btn-primary w-full"

          >

            {busy
              ? 'Processing...'
              : method === 'COD'
                ? 'Place COD Order'
                : `Pay ${formatPrice(
                    checkout.total_amount
                  )}`}

          </button>

          <button
            disabled={busy}
            onClick={checkStatus}
            className="btn-outline w-full"
          >

            Check Payment Status

          </button>

          {status === 'FAILED' && !busy && (

            <p className="text-sm text-red-600">
              Your latest payment attempt failed.
              You may retry the same payment order.
            </p>

          )}

          <Link
            to="/cart"
            className="block text-center text-blue-600"
          >

            Return to Cart

          </Link>

        </aside>

      </div>

    </div>
  )
}