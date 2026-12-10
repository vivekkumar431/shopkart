import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'

import { catalog } from '../../services/catalogService'

import {
  Panel, Field, PageHeading,
  inputClass, primaryButton,
  secondaryButton, errorMessage,
} from '../../components/admin/CatalogUI'

export default function Inventory() {

  const [rows, setRows] = useState([])
  const [lowStock, setLowStock] = useState(false)
  const [selected, setSelected] = useState(null)
  const [history, setHistory] = useState([])
  const [busy, setBusy] = useState(false)

  const [form, setForm] = useState({
    type: 'IN',
    quantity: 1,
    reason: '',
  })

  const load = async () => {

    try {

      setRows(await catalog.inventory(lowStock))

    } catch (error) {

      toast.error(errorMessage(error))
    }
  }

  useEffect(() => {
    load()
  }, [lowStock])

  const select = async (row) => {

    setSelected(row)
    setHistory([])

    setForm({
      type: 'IN',
      quantity: 1,
      reason: '',
    })

    try {

      setHistory(
        await catalog.stockHistory(row.variant_id)
      )

    } catch (error) {

      toast.error(errorMessage(error))
    }
  }

  const adjust = async (event) => {

    event.preventDefault()
    setBusy(true)

    try {

      const result = await catalog.adjustStock(
        selected.variant_id,
        {
          ...form,
          quantity: Number(form.quantity),
        }
      )

      toast.success(result.message)

      setSelected(previous => ({
        ...previous,
        quantity: result.newStock,
        available_stock: result.availableStock,
      }))

      setHistory(
        await catalog.stockHistory(selected.variant_id)
      )

      setForm({
        type: 'IN',
        quantity: 1,
        reason: '',
      })

      await load()

    } catch (error) {

      toast.error(errorMessage(error))

    } finally {

      setBusy(false)
    }
  }

  return (
    <div className="space-y-6">

      <PageHeading
        title="Inventory Management"
        description="Track stock and inventory movements"
      />

      <div className="grid sm:grid-cols-3 gap-4">

        {[
          ['Visible SKUs', rows.length],
          ['Available Units', rows.reduce(
            (sum, r) => sum + Number(r.available_stock), 0
          )],
          ['Low Stock SKUs', rows.filter(
            r => r.available_stock <= r.low_stock_threshold
          ).length],
        ].map(([label, value]) => (

          <Panel key={label}>

            <p className="text-slate-500">{label}</p>

            <p className="text-3xl font-bold mt-2">
              {value}
            </p>

          </Panel>

        ))}

      </div>

      <Panel>

        <label className="flex items-center gap-2 mb-5">

          <input
            type="checkbox"
            checked={lowStock}
            onChange={e =>
              setLowStock(e.target.checked)
            }
          />

          Show low-stock products only

        </label>

        <div className="overflow-x-auto">

          <table className="w-full text-sm text-left">

            <thead className="bg-slate-50">

              <tr>
                {[
                  'Product', 'SKU', 'Total',
                  'Reserved', 'Available',
                  'Status', 'Action',
                ].map(h => (
                  <th key={h} className="p-3">{h}</th>
                ))}
              </tr>

            </thead>

            <tbody>

              {rows.map(row => (

                <tr key={row.id} className="border-b">

                  <td className="p-3">
                    {row.product_name}
                  </td>

                  <td className="p-3">{row.sku}</td>

                  <td className="p-3">{row.quantity}</td>

                  <td className="p-3">
                    {row.reserved_quantity}
                  </td>

                  <td className="p-3">
                    {row.available_stock}
                  </td>

                  <td className="p-3">

                    <span className={
                      row.available_stock
                        <= row.low_stock_threshold
                        ? 'text-red-600'
                        : 'text-green-700'
                    }>

                      {row.available_stock === 0
                        ? 'Out of Stock'
                        : row.available_stock
                          <= row.low_stock_threshold
                          ? 'Low Stock'
                          : 'In Stock'}

                    </span>

                  </td>

                  <td className="p-3">

                    <button
                      disabled={busy}
                      className="text-blue-600"
                      onClick={() => select(row)}
                    >
                      Adjust Stock
                    </button>

                  </td>

                </tr>

              ))}

            </tbody>

          </table>

        </div>

      </Panel>

      {selected && (

        <Panel>

          <div className="flex justify-between mb-5">

            <h2 className="text-lg font-semibold">
              Adjust Stock: {selected.sku}
            </h2>

            <button
              disabled={busy}
              onClick={() => setSelected(null)}
              className={secondaryButton}
            >
              Close
            </button>

          </div>

          <p className="mb-4">
            Available stock: {selected.available_stock}
          </p>

          <form
            onSubmit={adjust}
            className="grid md:grid-cols-3 gap-4"
          >

            <Field label="Transaction Type">

              <select
                className={inputClass}
                value={form.type}
                onChange={e => setForm({
                  ...form,
                  type: e.target.value,
                })}
              >

                <option value="IN">Stock IN</option>
                <option value="OUT">Stock OUT</option>

              </select>

            </Field>

            <Field label="Quantity">

              <input
                required
                type="number"
                min={1}
                max={1000000}
                className={inputClass}
                value={form.quantity}
                onChange={e => setForm({
                  ...form,
                  quantity: e.target.value,
                })}
              />

            </Field>

            <Field label="Reason">

              <input
                required
                maxLength={255}
                className={inputClass}
                value={form.reason}
                onChange={e => setForm({
                  ...form,
                  reason: e.target.value,
                })}
              />

            </Field>

            <button
              disabled={busy}
              className={primaryButton}
            >
              {busy ? 'Updating...' : 'Update Stock'}
            </button>

          </form>

          <h3 className="font-semibold mt-8 mb-4">
            Transaction History
          </h3>

          <div className="overflow-x-auto">

            <table className="w-full text-sm text-left">

              <thead className="bg-slate-50">

                <tr>
                  {[
                    'Type', 'Quantity', 'Previous',
                    'New', 'Reason', 'Updated By', 'Date',
                  ].map(h => (
                    <th key={h} className="p-3">{h}</th>
                  ))}
                </tr>

              </thead>

              <tbody>

                {history.map(h => (

                  <tr key={h.id} className="border-b">

                    <td className="p-3">
                      {h.transaction_type}
                    </td>

                    <td className="p-3">{h.quantity}</td>

                    <td className="p-3">
                      {h.previous_stock}
                    </td>

                    <td className="p-3">{h.new_stock}</td>

                    <td className="p-3">{h.reason}</td>

                    <td className="p-3">
                      {h.performed_by}
                    </td>

                    <td className="p-3">
                      {new Date(h.created_at).toLocaleString()}
                    </td>

                  </tr>

                ))}

              </tbody>

            </table>

          </div>

        </Panel>

      )}

    </div>
  )
}