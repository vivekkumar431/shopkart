import { Link } from 'react-router-dom'

import {
  Package,
  ArrowRight,
} from 'lucide-react'

import {
  formatPrice,
} from '../../utils/formatters'

export default function ProductCard({ product }) {

  return (

    <article className="group border border-slate-200
      rounded-xl overflow-hidden bg-white
      hover:shadow-lg transition-shadow">

      <Link to={`/products/${product.id}`}>

        <div className="relative aspect-square
          bg-slate-50 overflow-hidden">

          {product.image_url ? (

            <img
              src={product.image_url}
              alt={product.name}
              loading="lazy"
              className="w-full h-full object-contain
                p-4 group-hover:scale-105
                transition-transform duration-300"
            />

          ) : (

            <div className="h-full flex items-center
              justify-center">

              <Package
                size={64}
                className="text-slate-300"
              />

            </div>

          )}

          {product.featured && (

            <span className="absolute top-3 left-3
              bg-blue-600 text-white text-xs
              px-3 py-1 rounded-full">

              Featured

            </span>

          )}

        </div>

      </Link>

      <div className="p-4 space-y-2">

        <p className="text-xs text-slate-500">

          {product.brand_name}

        </p>

        <Link
          to={`/products/${product.id}`}
          className="block font-semibold
            line-clamp-2 hover:text-blue-600"
        >

          {product.name}

        </Link>

        <p className="text-xs text-slate-500">

          {product.category_name}

        </p>

        <p className="font-bold text-lg">

          {formatPrice(product.price)}

        </p>

        <Link
          to={`/products/${product.id}`}
          className="flex justify-center items-center
            gap-2 border border-blue-600
            text-blue-600 hover:bg-blue-600
            hover:text-white transition
            rounded-lg py-2.5 text-sm font-medium"
        >

          View Product

          <ArrowRight size={16} />

        </Link>

      </div>

    </article>
  )
}