import { Minus, Plus } from 'lucide-react'

export default function QuantitySelector({

  quantity,
  max,
  onChange,

}) {

  return (

    <div className="inline-flex items-center
      border border-slate-300 rounded-lg overflow-hidden">

      <button
        aria-label="Decrease quantity"
        disabled={quantity <= 1 || max === 0}
        onClick={() => onChange(quantity - 1)}
        className="p-3 hover:bg-slate-100
          disabled:opacity-40"
      >

        <Minus size={18} />

      </button>

      <span className="px-5 font-semibold">

        {quantity}

      </span>

      <button
        aria-label="Increase quantity"
        disabled={quantity >= max}
        onClick={() => onChange(quantity + 1)}
        className="p-3 hover:bg-slate-100
          disabled:opacity-40"
      >

        <Plus size={18} />

      </button>

    </div>
  )
}