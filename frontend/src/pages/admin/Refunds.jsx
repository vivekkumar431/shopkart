
import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'

import { adminOrderService } from '../../services/orderService'

import {
  formatPrice,
  getErrorMessage,
} from '../../utils/formatters'

import OrderStatusBadge from '../../components/customer/OrderStatusBadge'

export default function Refunds() {

  const [rows, setRows] = useState([])
  const [busy, setBusy] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  // Load refund records

  const load = useCallback(async () => {

    setLoading(true)
    setError('')

    try {

      const response = await adminOrderService.refunds()

      setRows(Array.isArray(response) ? response : [])

    } catch (error) {

      const message = getErrorMessage(error)

      setError(message)
      toast.error(message)

    } finally {

      setLoading(false)

    }

  }, [])

  // Load refunds when component mounts

  useEffect(() => {

    load()

  }, [load])

  // Confirm manual refund

  const confirmManual = async id => {

    if (busy || loading) return

    const reference = window.prompt(
      'Enter verified payout transaction reference'
    )

    if (!reference?.trim()) {
      return
    }

    const payoutReference = reference.trim()

    if (payoutReference.length > 93) {

      toast.error(
        'Transaction reference cannot exceed 93 characters'
      )

      return
    }

    const confirmed = window.confirm(
      'Confirm that the actual payout is completed?'
    )

    if (!confirmed) {
      return
    }

    setBusy(true)

    try {

      await adminOrderService.confirmManualRefund(
        id,
        payoutReference
      )

      toast.success('Refund recorded successfully')

      await load()

    } catch (error) {

      toast.error(getErrorMessage(error))

    } finally {

      setBusy(false)

    }
  }

  return (
    <div className="space-y-6">

      {/* Page Header */}

      <div className="flex flex-wrap justify-between items-center gap-4">

        <div>

          <h1 className="text-2xl font-bold">
            Refund Management
          </h1>

          <p className="text-sm text-slate-500 mt-1">
            Manage customer refunds and payment recovery.
          </p>

        </div>

        <button
          type="button"
          onClick={load}
          disabled={loading || busy}
          className="btn-outline disabled:opacity-50"
        >
          {loading ? 'Refreshing...' : 'Refresh'}
        </button>

      </div>

      {/* Refund Summary */}

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">

        <div className="border rounded-xl bg-white p-5">

          <p className="text-sm text-slate-500">
            Loaded Refunds
          </p>

          <h2 className="text-2xl font-bold mt-2">
            {rows.length}
          </h2>

        </div>

        <div className="border rounded-xl bg-white p-5">

          <p className="text-sm text-slate-500">
            Processed
          </p>

          <h2 className="text-2xl font-bold text-green-600 mt-2">

            {rows.filter(
              row => row.status === 'PROCESSED'
            ).length}

          </h2>

        </div>

        <div className="border rounded-xl bg-white p-5">

          <p className="text-sm text-slate-500">
            Manual Payout Required
          </p>

          <h2 className="text-2xl font-bold text-blue-600 mt-2">

            {rows.filter(
              row => row.status === 'MANUAL_REQUIRED'
            ).length}

          </h2>

        </div>

        <div className="border rounded-xl bg-white p-5">

          <p className="text-sm text-slate-500">
            Review Required
          </p>

          <h2 className="text-2xl font-bold text-amber-600 mt-2">

            {rows.filter(row =>
              ['UNKNOWN', 'FAILED'].includes(row.status)
            ).length}

          </h2>

        </div>

      </div>

      {/* Error Message */}

      {error && (

        <div className="border border-red-200 bg-red-50 rounded-lg p-4">

          <p className="text-red-600">
            {error}
          </p>

          <button
            type="button"
            onClick={load}
            disabled={loading || busy}
            className="btn-outline mt-3"
          >
            Try Again
          </button>

        </div>

      )}

      {/* Refund Table */}

      <div className="overflow-x-auto border rounded-xl bg-white">

        <table className="w-full text-sm">

          <thead className="bg-slate-100">

            <tr>

              {[
                'Refund ID',
                'Order ID',
                'Amount',
                'Method',
                'Status',
                'Action',
              ].map(label => (

                <th
                  key={label}
                  className="text-left p-4 font-semibold whitespace-nowrap"
                >
                  {label}
                </th>

              ))}

            </tr>

          </thead>

          <tbody>

            {/* Loading State */}

            {loading && (

              <tr>

                <td
                  colSpan={6}
                  className="p-10 text-center text-slate-500"
                >
                  Loading refund records...
                </td>

              </tr>

            )}

            {/* Error State */}

            {!loading && error && (

              <tr>

                <td
                  colSpan={6}
                  className="p-10 text-center text-red-500"
                >
                  Unable to load refund records.
                </td>

              </tr>

            )}

            {/* Empty State */}

            {!loading &&
              !error &&
              rows.length === 0 && (

                <tr>

                  <td
                    colSpan={6}
                    className="p-10 text-center text-slate-500"
                  >
                    No refund records found.
                  </td>

                </tr>

              )}

            {/* Refund Records */}

            {!loading &&
              !error &&
              rows.map(row => (

                <tr
                  key={row.id}
                  className="border-t hover:bg-slate-50 transition-colors"
                >

                  {/* Refund ID */}

                  <td className="p-4 font-medium">
                    #{row.id}
                  </td>

                  {/* Order ID */}

                  <td className="p-4">

                    {row.order_id ?? 'Payment recovery'}

                  </td>

                  {/* Refund Amount */}

                  <td className="p-4 font-semibold whitespace-nowrap">

                    {formatPrice(row.amount ?? 0)}

                  </td>

                  {/* Refund Method */}

                  <td className="p-4">

                    {row.refund_method}

                  </td>

                  {/* Refund Status */}

                  <td className="p-4">

                    <OrderStatusBadge
                      status={row.status}
                    />

                  </td>

                  {/* Refund Actions */}

                  <td className="p-4">

                    {row.status === 'MANUAL_REQUIRED' && (

                      <button
                        type="button"
                        disabled={busy || loading}
                        onClick={() => confirmManual(row.id)}
                        className="text-blue-600 font-medium hover:underline disabled:opacity-50 disabled:cursor-not-allowed"
                      >
                        {busy
                          ? 'Processing...'
                          : 'Confirm Payout'}
                      </button>

                    )}

                    {['UNKNOWN', 'FAILED'].includes(
                      row.status
                    ) && (

                      <span className="text-amber-700 font-medium">
                        Review Required
                      </span>

                    )}

                    {row.status === 'PROCESSED' && (

                      <span className="text-green-600 font-medium">
                        Completed
                      </span>

                    )}

                    {[
                      'QUEUED',
                      'SUBMITTING',
                      'PENDING',
                    ].includes(row.status) && (

                      <span className="text-slate-500">
                        In Progress
                      </span>

                    )}

                  </td>

                </tr>

              ))}

          </tbody>

        </table>

      </div>

      {/* Refund Information */}

      <div className="bg-blue-50 border border-blue-200 rounded-xl p-4">

        <h3 className="font-semibold text-blue-800 mb-2">
          Important Refund Information
        </h3>

        <p className="text-sm text-slate-600">

          Razorpay refunds are processed through the backend
          refund service. Manual payouts must be completed
          and verified before confirming them in this panel.

          Failed or unknown refunds require manual review
          before initiating another payout.

        </p>

      </div>

    </div>
  )
}
