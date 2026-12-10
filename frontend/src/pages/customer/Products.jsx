import { useEffect, useState } from 'react'

import {
  useDispatch,
  useSelector,
} from 'react-redux'

import {
  useSearchParams,
  Link,
} from 'react-router-dom'

import {
  Search,
  SlidersHorizontal,
} from 'lucide-react'

import {
  fetchProducts,
  fetchCatalog,
} from '../../features/product/productSlice'

import ProductFilters from
  '../../components/customer/ProductFilters'

import ProductGrid from
  '../../components/customer/ProductGrid'

import Pagination from
  '../../components/customer/Pagination'

import Loader from '../../components/common/Loader'
import ErrorState from '../../components/common/ErrorState'

export default function Products() {

  const dispatch = useDispatch()

  const [params, setParams] = useSearchParams()

  const [showFilters, setShowFilters] = useState(false)

  const [searchInput, setSearchInput] = useState(
    params.get('search') || ''
  )

  const query = params.toString()

  const filters = {

    categoryId: params.get('categoryId') || '',
    brandId: params.get('brandId') || '',
    minPrice: params.get('minPrice') || '',
    maxPrice: params.get('maxPrice') || '',
    featured: params.get('featured') || '',
  }

  const sort = params.get('sort') || 'latest'

  const requestedPage = Math.max(
    0,
    Number.parseInt(params.get('page') || '0', 10) || 0
  )

  const {

    products,
    categories,
    brands,
    totalPages,
    totalElements,
    loading,
    error,
    catalogError,

  } = useSelector(state => state.product)

  const loadProducts = () => {

    const current = new URLSearchParams(query)

    const request = {

      search: current.get('search') || '',
      categoryId: current.get('categoryId') || undefined,
      brandId: current.get('brandId') || undefined,
      minPrice: current.get('minPrice') || undefined,
      maxPrice: current.get('maxPrice') || undefined,
      featured: current.get('featured') === 'true',
      sort: current.get('sort') || 'latest',
      page: requestedPage,
      size: 12,
    }

    return dispatch(fetchProducts(request))
  }

  useEffect(() => {

    const promise = loadProducts()

    setSearchInput(
      new URLSearchParams(query).get('search') || ''
    )

    return () => promise.abort()

  }, [query, dispatch])

  const updateParams = (values, resetPage = true) => {

    const next = new URLSearchParams(params)

    Object.entries(values).forEach(([key, value]) => {

      if (value === '' || value == null) {

        next.delete(key)

      } else {

        next.set(key, String(value))
      }
    })

    if (resetPage) next.delete('page')

    setParams(next)
  }

  const applyFilters = (values) => {

    updateParams(values)

    setShowFilters(false)
  }

  const resetFilters = () => {

    updateParams({
      categoryId: '',
      brandId: '',
      minPrice: '',
      maxPrice: '',
      featured: '',
    })
  }

  const submitSearch = (event) => {

    event.preventDefault()

    updateParams({
      search: searchInput.trim(),
    })
  }

  return (

    <div className="page-container py-8">

      <div className="text-sm text-slate-500 mb-6">

        <Link to="/">Home</Link>
        {' / Products'}

      </div>

      <h1 className="section-title mb-6">

        All Products

      </h1>

      <div className="grid lg:grid-cols-[250px_1fr] gap-6">

        <aside className={
          showFilters ? 'block' : 'hidden lg:block'
        }>

          {catalogError && (

            <ErrorState
              message={catalogError}
              onRetry={() => dispatch(fetchCatalog())}
            />

          )}

          <ProductFilters
            key={JSON.stringify(filters)}
            categories={categories}
            brands={brands}
            filters={filters}
            onApply={applyFilters}
            onReset={resetFilters}
          />

        </aside>

        <section>

          <div className="flex flex-wrap items-center
            gap-3 mb-6">

            <form
              onSubmit={submitSearch}
              className="flex flex-1 min-w-[180px]"
            >

              <input
                type="search"
                aria-label="Search products"
                placeholder="Search products..."
                value={searchInput}
                onChange={e =>
                  setSearchInput(e.target.value)
                }
                className="form-input rounded-r-none"
              />

              <button
                aria-label="Submit search"
                className="bg-blue-600 text-white
                  px-4 rounded-r-lg"
              >

                <Search size={20} />

              </button>

            </form>

            <button
              className="btn-outline lg:hidden"
              aria-expanded={showFilters}
              onClick={() => setShowFilters(!showFilters)}
            >

              <SlidersHorizontal size={20} />

            </button>

            <select
              aria-label="Sort products"
              className="form-input w-auto"
              value={sort}
              onChange={e =>
                updateParams({ sort: e.target.value })
              }
            >

              <option value="latest">Latest Products</option>

              <option value="price_asc">
                Price: Low to High
              </option>

              <option value="price_desc">
                Price: High to Low
              </option>

              <option value="name_asc">
                Name: A to Z
              </option>

              <option value="name_desc">
                Name: Z to A
              </option>

            </select>

          </div>

          {!loading && !error && (

            <p className="text-sm text-slate-500 mb-5">

              {totalElements} products found

              {params.get('search') && (
                <> for "{params.get('search')}"</>
              )}

            </p>

          )}

          {loading ? (

            <Loader message="Loading products..." />

          ) : error ? (

            <ErrorState
              message={error}
              onRetry={loadProducts}
            />

          ) : (

            <>

              <ProductGrid products={products} />

              <Pagination
                page={requestedPage}
                totalPages={totalPages}
                onChange={page => {

                  updateParams({ page }, false)

                  window.scrollTo({
                    top: 0,
                    behavior: 'smooth',
                  })
                }}
              />

            </>

          )}

        </section>

      </div>

    </div>
  )
}