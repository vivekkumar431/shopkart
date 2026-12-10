import { useEffect } from 'react'
import { useDispatch, useSelector } from 'react-redux'
import { Link } from 'react-router-dom'
import { ArrowRight } from 'lucide-react'

import {
  fetchFeaturedProducts,
} from '../../features/product/productSlice'

import ProductGrid from './ProductGrid'
import Loader from '../common/Loader'
import ErrorState from '../common/ErrorState'

export default function FeaturedProducts() {

  const dispatch = useDispatch()

  const {
    featuredProducts,
    featuredLoading,
    featuredError,
  } = useSelector(state => state.product)

  useEffect(() => {

    dispatch(fetchFeaturedProducts())

  }, [dispatch])

  return (

    <section className="py-10">

      <div className="flex items-center
        justify-between gap-4 mb-8">

        <h2 className="section-title">

          Featured Products

        </h2>

        <Link
          to="/products?featured=true"
          className="flex items-center gap-2
            text-blue-600 font-medium text-sm"
        >

          View All

          <ArrowRight size={18} />

        </Link>

      </div>

      {featuredLoading ? (

        <Loader />

      ) : featuredError ? (

        <ErrorState
          message={featuredError}
          onRetry={() => dispatch(fetchFeaturedProducts())}
        />

      ) : (

        <ProductGrid products={featuredProducts} />

      )}

    </section>
  )
}