import { Link } from 'react-router-dom'
import { Trash2, Package } from 'lucide-react'

import QuantitySelector from './QuantitySelector'
import { formatPrice } from '../../utils/formatters'

export default function CartItem({
  item,
  loading,
  onUpdate,
  onRemove,
}) {

  const available = Number(item.available_stock)

  const invalid =
    !Number(item.purchasable) ||
    item.quantity > available

  return (

    <article className="border border-slate-200
      rounded-xl p-4 flex flex-col sm:flex-row gap-4">

      <Link
        to={`/products/${item.product_id}`}
        className="w-28 h-28 bg-slate-50
          rounded-lg flex items-center justify-center"
      >

        {item.image_url ? (

          <img
            src={item.image_url}
            alt={item.product_name}
            className="w-full h-full object-contain"
          />

        ) : <Package size={40} />}

      </Link>

      <div className="flex-1 space-y-2">

        <Link
          to={`/products/${item.product_id}`}
          className="font-bold hover:text-blue-600"
        >

          {item.product_name}

        </Link>

        <p className="text-sm text-slate-500">
          Size: {item.size} | Color: {item.color}
        </p>

        <p className="font-semibold">
          {formatPrice(item.unit_price)}
        </p>

        <fieldset disabled={loading}>

          <QuantitySelector
            quantity={item.quantity}
            max={Math.min(10, available)}
            onChange={onUpdate}
          />

        </fieldset>

        {invalid && (

          <p className="text-red-600 text-sm">
            Stock changed or product unavailable.
            Update or remove this item.
          </p>

        )}

      </div>

      <div className="flex sm:flex-col
        justify-between items-end gap-3">

        <strong>
          {formatPrice(
            Number(item.unit_price) * item.quantity
          )}
        </strong>

        <button
          disabled={loading}
          onClick={onRemove}
          className="text-red-600 flex items-center gap-2"
        >

          <Trash2 size={18} />
          Remove

        </button>

      </div>

    </article>
  )
}