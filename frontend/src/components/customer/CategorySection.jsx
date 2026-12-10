import { useSelector, useDispatch } from 'react-redux'
import { Link } from 'react-router-dom'

import {
  Shirt,
  Smartphone,
  Watch,
  Armchair,
  ShoppingBag,
  Laptop,
  Footprints,
  Package,
} from 'lucide-react'

import {
  fetchCatalog,
} from '../../features/product/productSlice'

import Loader from '../common/Loader'
import ErrorState from '../common/ErrorState'

const icons = [
  Shirt,
  Smartphone,
  Watch,
  Armchair,
  ShoppingBag,
  Laptop,
  Footprints,
  Package,
]

export default function CategorySection() {

  const dispatch = useDispatch()

  const {
    categories,
    catalogLoading,
    catalogError,
  } = useSelector(state => state.product)

  const mainCategories = categories.filter(
    category => category.parent_id == null
  )

  if (catalogLoading) return <Loader />

  if (catalogError) {

    return (

      <ErrorState
        message={catalogError}
        onRetry={() => dispatch(fetchCatalog())}
      />

    )
  }

  return (

    <section className="py-12">

      <h2 className="section-title text-center mb-8">
        Shop by Category
      </h2>

      {mainCategories.length === 0 && (

        <p className="text-center text-slate-500">
          New categories are coming soon.
        </p>

      )}

      <div className="grid grid-cols-2
        sm:grid-cols-4 lg:grid-cols-6 gap-6">

        {mainCategories.map((category, index) => {

          const Icon = icons[index % icons.length]

          return (

            <Link
              key={category.id}
              to={`/products?categoryId=${category.id}`}
              className="group text-center"
            >

              <div className="w-24 h-24 md:w-28 md:h-28
                mx-auto bg-blue-50 rounded-full
                flex items-center justify-center
                group-hover:bg-blue-100 transition">

                <Icon
                  size={40}
                  className="text-blue-600"
                />

              </div>

              <h3 className="font-medium mt-4
                group-hover:text-blue-600">

                {category.name}

              </h3>

            </Link>

          )
        })}

      </div>

    </section>
  )
}