import { useState } from 'react'
import { SlidersHorizontal } from 'lucide-react'

export default function ProductFilters({

  categories,
  brands,
  filters,
  onApply,
  onReset,

}) {

  const [draft, setDraft] = useState(filters)

  const [error, setError] = useState('')

  const update = (key, value) => {

    setDraft(previous => ({
      ...previous,
      [key]: value,
    }))
  }

  const submit = (event) => {

    event.preventDefault()

    if (
      draft.minPrice !== ''
      && draft.maxPrice !== ''
      && Number(draft.minPrice) > Number(draft.maxPrice)
    ) {

      setError('Minimum price cannot exceed maximum price')
      return
    }

    setError('')

    onApply(draft)
  }

  return (

    <form
      onSubmit={submit}
      className="border border-slate-200
        rounded-xl p-5 bg-white space-y-6"
    >

      <div className="flex items-center gap-2">

        <SlidersHorizontal size={20} />

        <h2 className="font-bold text-lg">

          Filters

        </h2>

      </div>

      <div className="space-y-3">

        <label
          htmlFor="category-filter"
          className="font-semibold"
        >
          Category
        </label>

        <select
          id="category-filter"
          className="form-input"
          value={draft.categoryId}
          onChange={e =>
            update('categoryId', e.target.value)
          }
        >

          <option value="">All Categories</option>

          {categories.map(category => (

            <option
              key={category.id}
              value={category.id}
            >

              {category.parent_id ? '↳ ' : ''}
              {category.name}

            </option>

          ))}

        </select>

      </div>

      <div className="space-y-3">

        <label
          htmlFor="brand-filter"
          className="font-semibold"
        >
          Brand
        </label>

        <select
          id="brand-filter"
          className="form-input"
          value={draft.brandId}
          onChange={e =>
            update('brandId', e.target.value)
          }
        >

          <option value="">All Brands</option>

          {brands.map(brand => (

            <option key={brand.id} value={brand.id}>

              {brand.name}

            </option>

          ))}

        </select>

      </div>

      <div className="space-y-3">

        <h3 className="font-semibold">

          Price Range

        </h3>

        <label className="block text-sm">

          Minimum Price (₹)

          <input
            type="number"
            min="0"
            step="0.01"
            placeholder="0"
            value={draft.minPrice}
            className="form-input mt-2"
            onChange={e =>
              update('minPrice', e.target.value)
            }
          />

        </label>

        <label className="block text-sm">

          Maximum Price (₹)

          <input
            type="number"
            min="0"
            step="0.01"
            placeholder="10000"
            value={draft.maxPrice}
            className="form-input mt-2"
            onChange={e =>
              update('maxPrice', e.target.value)
            }
          />

        </label>

      </div>

      <label className="flex items-center gap-2">

        <input
          type="checkbox"
          checked={draft.featured === 'true'}
          onChange={e =>
            update('featured', e.target.checked ? 'true' : '')
          }
        />

        Featured products only

      </label>

      {error && (

        <p role="alert" className="text-red-600 text-sm">
          {error}
        </p>

      )}

      <button className="btn-primary w-full">

        Apply Filters

      </button>

      <button
        type="button"
        onClick={onReset}
        className="btn-outline w-full"
      >

        Clear Filters

      </button>

    </form>
  )
}