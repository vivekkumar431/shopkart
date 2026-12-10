import { useDispatch, useSelector } from 'react-redux'
import { Link } from 'react-router-dom'
import { Trash2 } from 'lucide-react'
import toast from 'react-hot-toast'

import {
  changeWishlist,
  loadWishlist,
} from '../../features/wishlist/wishlistSlice'

import ProductCard from '../../components/customer/ProductCard'
import Loader from '../../components/common/Loader'
import EmptyState from '../../components/common/EmptyState'
import ErrorState from '../../components/common/ErrorState'

export default function Wishlist() {

  const dispatch = useDispatch()

  const { items, loading, error } = useSelector(
    state => state.wishlist
  )

  const remove = async productId => {

    try {

      await dispatch(changeWishlist({
        productId,
        remove: true,
      })).unwrap()

      toast.success('Removed from wishlist')

    } catch (error) {

      toast.error(String(error))
    }
  }

  if (loading && !items.length) {
    return <Loader />
  }

  if (error && !items.length) {

    return (
      <ErrorState
        message={error}
        onRetry={() => dispatch(loadWishlist())}
      />
    )
  }

  if (!items.length) {

    return (
      <EmptyState
        title="Your wishlist is empty"
        message="Save products you love for later."
      />
    )
  }

  return (

    <div className="page-container py-10">

      <h1 className="section-title mb-8">
        My Wishlist
      </h1>

      <div className="grid grid-cols-2
        md:grid-cols-3 lg:grid-cols-4 gap-5">

        {items.map(product => (

          <div key={product.id} className="space-y-3">

            <ProductCard product={product} />

            {product.status !== 'ACTIVE' && (

              <p className="text-red-600 text-sm">
                Currently unavailable
              </p>

            )}

            <button
              disabled={loading}
              onClick={() => remove(product.id)}
              className="btn-outline w-full flex
                items-center justify-center gap-2"
            >

              <Trash2 size={18} />
              Remove

            </button>

          </div>

        ))}

      </div>

      <Link
        to="/products"
        className="btn-primary inline-block mt-8"
      >
        Explore Products
      </Link>

    </div>
  )
}