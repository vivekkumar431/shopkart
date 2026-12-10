
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import { adminOrderService } from '../../services/orderService'

import OrderStatusBadge from '../../components/customer/OrderStatusBadge'

import {
  formatPrice,
  getErrorMessage,
} from '../../utils/formatters'

const ORDER_STATUSES = [
  'CONFIRMED',
  'PROCESSING',
  'PACKED',
  'SHIPPED',
  'OUT_FOR_DELIVERY',
  'DELIVERED',
  'CANCELLED',
]

export default function Orders() {

  const [data, setData] = useState({
    content: [],
    totalPages: 0,
    totalElements: 0,
  })

  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [retry, setRetry] = useState(0)

  // Load orders with search, filter and pagination

  useEffect(() => {

    let active = true

    setLoading(true)
    setError('')

    const timer = setTimeout(async () => {

      try {

        const result = await adminOrderService.list({
          search: search.trim(),
          status,
          page,
          size: 20,
        })

        if (active) {

          setData({
            content: result.content ?? [],
            totalPages: result.totalPages ?? 0,
            totalElements: result.totalElements ?? 0,
          })

          setError('')

        }

      } catch (error) {

        if (active) {
          setError(getErrorMessage(error))
        }

      } finally {

        if (active) {
          setLoading(false)
        }

      }

    }, 300)

    return () => {

      active = false
      clearTimeout(timer)

    }

  }, [search, status, page, retry])

  return (
    <div className="space-y-6">

      {/* Page Header */}

      <div className="flex flex-wrap items-center justify-between gap-4">

        <div>

          <h1 className="text-2xl font-bold">
            Order Management
          </h1>

          <p className="text-sm text-slate-500 mt-1">
            Manage customer orders, payments and deliveries.
          </p>

        </div>

        <div className="bg-white border rounded-lg px-4 py-3">

          <p className="text-sm text-slate-500">
            Total Matching Orders
          </p>

          <p className="text-xl font-bold">
            {loading ? '...' : data.totalElements}
          </p>

        </div>

      </div>

      {/* Search and Filter */}

      <div className="flex flex-wrap gap-4">

        <input
          type="search"
          value={search}
          onChange={e => {

            setSearch(e.target.value)
            setPage(0)

          }}
          placeholder="Search order number..."
          className="border rounded-lg p-3 flex-1 min-w-0 bg-white"
        />

        <select
          value={status}
          onChange={e => {

            setStatus(e.target.value)
            setPage(0)

          }}
          className="border rounded-lg p-3 bg-white"
        >

          <option value="">
            All Statuses
          </option>

          {ORDER_STATUSES.map(value => (

            <option
              key={value}
              value={value}
            >
              {value.replaceAll('_', ' ')}
            </option>

          ))}

        </select>

        <button
          type="button"
          onClick={() => {

            setSearch('')
            setStatus('')
            setPage(0)

          }}
          className="btn-outline"
        >
          Reset Filters
        </button>

      </div>

      {/* Error Message */}

      {error && (

        <div className="bg-red-50 border border-red-200 rounded-lg p-4 space-y-3">

          <p className="text-red-600">
            {error}
          </p>

          <button
            type="button"
            onClick={() => setRetry(value => value + 1)}
            className="btn-outline"
          >
            Try Again
          </button>

        </div>

      )}

      {/* Orders Table */}

      <div className="overflow-x-auto bg-white border rounded-xl">

        <table className="w-full text-sm">

          <thead className="bg-slate-100">

            <tr>

              {[
                'Order',
                'Amount',
                'Payment',
                'Status',
                'Action',
              ].map(label => (

                <th
                  key={label}
                  className="p-4 text-left whitespace-nowrap font-semibold"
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
                  colSpan={5}
                  className="p-10 text-center text-slate-500"
                >
                  Loading orders...
                </td>

              </tr>

            )}

            {/* Error State */}

            {!loading && error && (

              <tr>

                <td
                  colSpan={5}
                  className="p-10 text-center text-red-500"
                >
                  Unable to load orders.
                </td>

              </tr>

            )}

            {/* Empty State */}

            {!loading &&
              !error &&
              data.content.length === 0 && (

                <tr>

                  <td
                    colSpan={5}
                    className="p-10 text-center text-slate-500"
                  >
                    No orders found.
                  </td>

                </tr>

              )}

            {/* Order Records */}

            {!loading &&
              !error &&
              data.content.map(order => (

                <tr
                  key={order.id}
                  className="border-t hover:bg-slate-50 transition-colors"
                >

                  {/* Order Number */}

                  <td className="p-4">

                    <p className="font-semibold break-all">
                      {order.order_number}
                    </p>

                    <p className="text-xs text-slate-500 mt-1">
                      Order ID: {order.id}
                    </p>

                  </td>

                  {/* Order Amount */}

                  <td className="p-4 whitespace-nowrap font-medium">

                    {formatPrice(order.total_amount ?? 0)}

                  </td>

                  {/* Payment Status */}

                  <td className="p-4">

                    <OrderStatusBadge
                      status={order.payment_status}
                    />

                    <p className="text-xs text-slate-500 mt-1">
                      {order.payment_method}
                    </p>

                  </td>

                  {/* Order Status */}

                  <td className="p-4">

                    <OrderStatusBadge
                      status={order.order_status}
                    />

                  </td>

                  {/* Manage Order */}

                  <td className="p-4">

                    <Link
                      to={`/admin/orders/${order.id}`}
                      className="text-blue-600 font-medium hover:underline"
                    >
                      Manage
                    </Link>

                  </td>

                </tr>

              ))}

          </tbody>

        </table>

      </div>

      {/* Pagination */}

      <div className="flex flex-wrap gap-4 items-center justify-between">

        <p className="text-sm text-slate-500">

          Showing {loading || error ? 0 : data.content.length} orders

        </p>

        <div className="flex gap-4 items-center">

          <button
            type="button"
            disabled={loading || page === 0}
            onClick={() =>
              setPage(previous => Math.max(0, previous - 1))
            }
            className="btn-outline disabled:opacity-50 disabled:cursor-not-allowed"
          >
            Previous
          </button>

          <span className="text-sm font-medium">

            {data.totalPages ? page + 1 : 0}
            {' / '}
            {data.totalPages}

          </span>

          <button
            type="button"
            disabled={
              loading ||
              error !== '' ||
              page + 1 >= data.totalPages
            }
            onClick={() =>
              setPage(previous => previous + 1)
            }
            className="btn-outline disabled:opacity-50 disabled:cursor-not-allowed"
          >
            Next
          </button>

        </div>

      </div>

    </div>
  )
}
