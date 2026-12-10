import { PackageSearch } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function EmptyState({

  title = 'No products found',

  message = 'Try changing your search or filters.',

}) {

  return (

    <div className="text-center py-20 px-4">

      <PackageSearch
        size={64}
        className="mx-auto text-slate-300 mb-5"
      />

      <h2 className="text-xl font-bold">
        {title}
      </h2>

      <p className="text-slate-500 mt-2 mb-6">
        {message}
      </p>

      <Link to="/products" className="btn-primary">
        Browse Products
      </Link>

    </div>
  )
}