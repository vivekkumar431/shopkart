
import { useEffect, useState } from 'react'
import {
  Link,
  useParams,
  useNavigate,
} from 'react-router-dom'

import toast from 'react-hot-toast'

import { orderService } from '../../services/orderService'
import { getErrorMessage } from '../../utils/formatters'
import Loader from '../../components/common/Loader'

export default function ReturnRequest() {

  const { id, itemId } = useParams()
  const navigate = useNavigate()

  const [item, setItem] = useState(null)
  const [quantity, setQuantity] = useState(1)
  const [reason, setReason] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  // Load order item details
  useEffect(() => {

    let active = true

    setItem(null)
    setError('')
    setQuantity(1)
    setReason('')

    orderService.details(id)

      .then(data => {

        if (!active) return

        if (data.order?.order_status !== 'DELIVERED') {

          setError('Only delivered orders can be returned')
          return
        }

        const selected = (data.items ?? []).find(
          row => String(row.id) === String(itemId)
        )

        if (!selected) {

          setError('Order item not found')
          return
        }

        setItem(selected)

      })

      .catch(error => {

        if (active) {
          setError(getErrorMessage(error))
        }

      })

    return () => {
      active = false
    }

  }, [id, itemId])

  // Calculate maximum return quantity
  const maxQuantity = item
    ? Math.max(
        0,
        Number(item.quantity) -
        Number(item.returned_quantity ?? 0)
      )
    : 0

  // Submit return request
  const submit = async event => {

    event.preventDefault()

    if (busy || !item) return

    const returnQuantity = Number(quantity)
    const returnReason = reason.trim()

    // Validate quantity
    if (
      !Number.isInteger(returnQuantity) ||
      returnQuantity < 1 ||
      returnQuantity > maxQuantity
    ) {

      toast.error('Enter a valid return quantity')
      return
    }

    // Validate reason
    if (!returnReason) {

      toast.error('Enter reason for return')
      return
    }

    if (returnReason.length > 500) {

      toast.error('Reason cannot exceed 500 characters')
      return
    }

    setBusy(true)

    try {

      await orderService.requestReturn(id, {
        orderItemId: Number(itemId),
        quantity: returnQuantity,
        reason: returnReason,
      })

      toast.success('Return request submitted successfully')

      navigate(`/orders/${id}`)

    } catch (error) {

      toast.error(getErrorMessage(error))

    } finally {

      setBusy(false)

    }
  }

  // Error state
  if (error) {

    return (
      <div className="page-container py-10 space-y-4">

        <p className="text-red-600">
          {error}
        </p>

        <Link
          to={`/orders/${id}`}
          className="text-blue-600 hover:underline"
        >
          ← Back to Order Details
        </Link>

      </div>
    )
  }

  // Loading state
  if (!item) {
    return <Loader />
  }

  // No remaining return quantity
  if (maxQuantity <= 0) {

    return (
      <div className="page-container py-10 space-y-4">

        <p className="text-red-600">
          No remaining quantity available for return.
        </p>

        <Link
          to={`/orders/${id}`}
          className="text-blue-600 hover:underline"
        >
          ← Back to Order Details
        </Link>

      </div>
    )
  }

  return (
    <div className="page-container py-10">

      <div className="max-w-xl mx-auto space-y-4">

        {/* Back Link */}

        <Link
          to={`/orders/${id}`}
          className="text-blue-600 hover:underline"
        >
          ← Back to Order Details
        </Link>

        {/* Return Request Form */}

        <form
          onSubmit={submit}
          className="border rounded-xl p-6 bg-white space-y-5 shadow-sm"
        >

          <h1 className="text-2xl font-bold">
            Request Product Return
          </h1>

          {/* Product Details */}

          <div className="flex gap-4 bg-slate-50 rounded-lg p-4">

            {item.image_url && (

              <img
                src={item.image_url}
                alt={item.product_name}
                className="w-20 h-24 object-contain rounded-lg"
              />

            )}

            <div className="space-y-1">

              <p className="font-semibold">
                {item.product_name}
              </p>

              <p className="text-sm text-slate-500">
                {item.size} / {item.color}
              </p>

              <p className="text-sm">
                Purchased Quantity: {item.quantity}
              </p>

              <p className="text-sm">
                Returned Quantity: {item.returned_quantity ?? 0}
              </p>

              <p className="text-sm font-medium text-green-600">
                Remaining Quantity: {maxQuantity}
              </p>

            </div>

          </div>

          {/* Return Quantity */}

          <label className="block">

            <span className="font-medium">
              Return Quantity
            </span>

            <input
              type="number"
              min={1}
              max={maxQuantity}
              step={1}
              value={quantity}
              disabled={busy}
              onChange={e => setQuantity(e.target.value)}
              required
              className="border rounded-lg p-3 w-full mt-2"
            />

          </label>

          {/* Return Reason */}

          <label className="block">

            <span className="font-medium">
              Reason for Return
            </span>

            <textarea
              required
              maxLength={500}
              value={reason}
              disabled={busy}
              onChange={e => setReason(e.target.value)}
              placeholder="Please explain why you want to return this product..."
              className="border rounded-lg p-3 w-full mt-2 resize-none"
              rows={5}
            />

            <p className="text-xs text-slate-500 text-right mt-1">
              {reason.length}/500
            </p>

          </label>

          {/* Return Policy Information */}

          <div className="bg-blue-50 border border-blue-100 rounded-lg p-4">

            <h3 className="font-semibold text-blue-800 mb-2">
              Return Information
            </h3>

            <p className="text-sm text-slate-600">

              Your return request will be reviewed.
              Refund will be processed after the
              returned item is received and accepted.

            </p>

          </div>

          {/* Submit Button */}

          <button
            type="submit"
            disabled={busy}
            className="btn-primary w-full disabled:opacity-50 disabled:cursor-not-allowed"
          >
            {busy
              ? 'Submitting...'
              : 'Submit Return Request'}
          </button>

          {/* Cancel Button */}

          <Link
            to={`/orders/${id}`}
            className="btn-outline block w-full text-center"
          >
            Cancel
          </Link>

        </form>

      </div>

    </div>
  )
}
