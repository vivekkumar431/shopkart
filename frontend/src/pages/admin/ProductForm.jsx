import { useEffect, useState } from 'react'
import { useParams, useNavigate, Link } from 'react-router-dom'
import { Upload, Trash2 } from 'lucide-react'
import toast from 'react-hot-toast'

import { catalog } from '../../services/catalogService'

import {
  Panel, Field, PageHeading,
  inputClass, primaryButton, secondaryButton,
  slugify, money, errorMessage,
} from '../../components/admin/CatalogUI'

const emptyProduct = {
  name: '',
  slug: '',
  description: '',
  categoryId: '',
  brandId: '',
  status: 'DRAFT',
  featured: false,
}

const emptyVariant = {
  sku: '',
  size: 'Standard',
  color: 'Default',
  mrp: '',
  sellingPrice: '',
  lowStockThreshold: 5,
  active: true,
}

export default function ProductForm() {

  const { id } = useParams()
  const navigate = useNavigate()

  const [form, setForm] = useState(emptyProduct)
  const [variant, setVariant] = useState(emptyVariant)
  const [variantId, setVariantId] = useState(null)

  const [categories, setCategories] = useState([])
  const [brands, setBrands] = useState([])
  const [variants, setVariants] = useState([])
  const [images, setImages] = useState([])
  const [busy, setBusy] = useState(false)
  const [ready, setReady] = useState(false)

  const loadDetails = async () => {

    if (!id) return

    const data = await catalog.product(id)
    const p = data.product

    setForm({
      name: p.name,
      slug: p.slug,
      description: p.description,
      categoryId: p.category_id,
      brandId: p.brand_id,
      status: p.status,
      featured: Boolean(p.featured),
    })

    setVariants(data.variants)
    setImages(data.images)
  }

  useEffect(() => {

    setReady(false)

    if (!id) {
      setForm(emptyProduct)
      setVariants([])
      setImages([])
    }

    setVariant(emptyVariant)
    setVariantId(null)

    Promise.all([
      catalog.categories(),
      catalog.brands(),
      loadDetails(),
    ]).then(([c, b]) => {

      setCategories(c)
      setBrands(b)
      setReady(true)

    }).catch(error =>
      toast.error(errorMessage(error))
    )

  }, [id])

  const change = (key, value) =>
    setForm(previous => ({
      ...previous,
      [key]: value,
    }))

  const changeVariant = (key, value) =>
    setVariant(previous => ({
      ...previous,
      [key]: value,
    }))

  const save = async (event) => {

    event.preventDefault()
    setBusy(true)

    try {

      const result = await catalog.saveProduct(id, {
        ...form,
        categoryId: Number(form.categoryId),
        brandId: Number(form.brandId),
      })

      toast.success('Product saved successfully')

      if (!id) {
        navigate(
          `/admin/products/${result.id}/edit`,
          { replace: true }
        )
      }

    } catch (error) {

      toast.error(errorMessage(error))

    } finally {

      setBusy(false)
    }
  }

  const saveVariant = async (event) => {

    event.preventDefault()
    setBusy(true)

    try {

      await catalog.saveVariant(id, variantId, {
        ...variant,
        mrp: Number(variant.mrp),
        sellingPrice: Number(variant.sellingPrice),
        lowStockThreshold:
          Number(variant.lowStockThreshold),
      })

      toast.success('Variant saved')
      setVariant(emptyVariant)
      setVariantId(null)

      const data = await catalog.product(id)
      setVariants(data.variants)

    } catch (error) {

      toast.error(errorMessage(error))

    } finally {

      setBusy(false)
    }
  }

  const editVariant = (v) => {

    setVariantId(v.id)

    setVariant({
      sku: v.sku,
      size: v.size,
      color: v.color,
      mrp: v.mrp,
      sellingPrice: v.selling_price,
      lowStockThreshold: v.low_stock_threshold,
      active: Boolean(v.active),
    })
  }

  const uploadImages = async (event) => {

    const files = Array.from(event.target.files)

    event.target.value = ''

    if (!files.length) return

    setBusy(true)

    try {

      for (const file of files) {

        if (file.size > 5 * 1024 * 1024) {
          toast.error(`${file.name} exceeds 5 MB`)
          continue
        }

        try {

          await catalog.uploadImage(id, file)

          toast.success(`${file.name} uploaded`)

        } catch (error) {

          toast.error(errorMessage(error))
        }
      }

      const data = await catalog.product(id)
      setImages(data.images)

    } catch (error) {

      toast.error(errorMessage(error))

    } finally {

      setBusy(false)
    }
  }

  const deleteImage = async (imageId) => {

    if (!window.confirm('Delete this image?')) return

    setBusy(true)

    try {

      await catalog.deleteImage(id, imageId)

      setImages(previous =>
        previous.filter(image => image.id !== imageId)
      )

      toast.success('Image deleted')

    } catch (error) {

      toast.error(errorMessage(error))

    } finally {

      setBusy(false)
    }
  }

  if (!ready) {
    return <p>Loading product form...</p>
  }

  return (
    <div className="space-y-6">

      <PageHeading
        title={id ? 'Edit Product' : 'Add Product'}
        description="Manage product details, variants and images"
        action={
          <Link
            to="/admin/products"
            className={secondaryButton}
          >
            Back to Products
          </Link>
        }
      />

      <Panel>

        <h2 className="text-lg font-semibold mb-5">
          Basic Information
        </h2>

        <form onSubmit={save} className="space-y-5">

          <div className="grid md:grid-cols-2 gap-4">

            <Field label="Product Name">

              <input
                required
                maxLength={200}
                className={inputClass}
                value={form.name}
                onChange={e => setForm({
                  ...form,
                  name: e.target.value,
                  slug: id
                    ? form.slug
                    : slugify(e.target.value),
                })}
              />

            </Field>

            <Field label="Slug">

              <input
                required
                className={inputClass}
                value={form.slug}
                onChange={e =>
                  change('slug', e.target.value)
                }
              />

            </Field>

            <Field label="Category">

              <select
                required
                className={inputClass}
                value={form.categoryId}
                onChange={e =>
                  change('categoryId', e.target.value)
                }
              >

                <option value="">Select Category</option>

                {categories.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.parent_name
                      ? `${c.parent_name} / `
                      : ''}
                    {c.name}
                  </option>
                ))}

              </select>

            </Field>

            <Field label="Brand">

              <select
                required
                className={inputClass}
                value={form.brandId}
                onChange={e =>
                  change('brandId', e.target.value)
                }
              >

                <option value="">Select Brand</option>

                {brands.map(b => (
                  <option key={b.id} value={b.id}>
                    {b.name}
                  </option>
                ))}

              </select>

            </Field>

          </div>

          <Field label="Product Description">

            <textarea
              required
              rows={5}
              maxLength={20000}
              className={inputClass}
              value={form.description}
              onChange={e =>
                change('description', e.target.value)
              }
            />

          </Field>

          <Field label="Product Status">

            <select
              className={inputClass}
              value={form.status}
              onChange={e =>
                change('status', e.target.value)
              }
            >

              <option value="DRAFT">Draft</option>

              {id && (
                <option value="ACTIVE">Active</option>
              )}

              {id && (
                <option value="ARCHIVED">Archived</option>
              )}

            </select>

          </Field>

          <label className="flex gap-2 items-center">

            <input
              type="checkbox"
              checked={form.featured}
              onChange={e =>
                change('featured', e.target.checked)
              }
            />

            Featured Product

          </label>

          <button
            disabled={busy}
            className={primaryButton}
          >
            {busy ? 'Please wait...' : 'Save Product'}
          </button>

        </form>

      </Panel>

      {!id && (

        <Panel>
          Save the product as a draft first.
          Then add images, variants and inventory.
        </Panel>

      )}

      {id && (

        <>

          <Panel>

            <h2 className="text-lg font-semibold mb-4">
              Product Images
            </h2>

            <label className="flex flex-col items-center
              justify-center border-2 border-dashed
              border-slate-300 rounded-xl p-8
              cursor-pointer hover:bg-slate-50">

              <Upload className="text-blue-600 mb-3" />

              <span>
                Select multiple product images
              </span>

              <span className="text-sm text-slate-500">
                JPEG or PNG, maximum 5 MB each
              </span>

              <input
                type="file"
                multiple
                disabled={busy}
                accept="image/jpeg,image/png"
                onChange={uploadImages}
                className="mt-4 max-w-full"
              />

            </label>

            <div className="grid grid-cols-2
              md:grid-cols-4 gap-4 mt-5">

              {images.map(image => (

                <div
                  key={image.id}
                  className="relative"
                >

                  <img
                    src={image.image_url}
                    alt="Product"
                    className="w-full aspect-square
                      object-cover rounded-lg"
                  />

                  <button
                    type="button"
                    disabled={busy}
                    aria-label="Delete image"
                    onClick={() => deleteImage(image.id)}
                    className="absolute right-2 top-2
                      bg-white p-2 rounded-lg text-red-600"
                  >
                    <Trash2 size={16} />
                  </button>

                </div>

              ))}

            </div>

          </Panel>

          <Panel>

            <h2 className="text-lg font-semibold mb-5">
              Product Variants
            </h2>

            <form
              onSubmit={saveVariant}
              className="space-y-4"
            >

              <div className="grid md:grid-cols-3 gap-4">

                {[
                  ['sku', 'SKU'],
                  ['size', 'Size'],
                  ['color', 'Color'],
                  ['mrp', 'MRP'],
                  ['sellingPrice', 'Selling Price'],
                  ['lowStockThreshold', 'Low Stock Threshold'],
                ].map(([key, label]) => {

                  const numeric = [
                    'mrp',
                    'sellingPrice',
                    'lowStockThreshold',
                  ].includes(key)

                  return (

                    <Field key={key} label={label}>

                      <input
                        required
                        type={numeric ? 'number' : 'text'}
                        min={key === 'lowStockThreshold'
                          ? 0
                          : numeric ? 0.01 : undefined}
                        step={key === 'lowStockThreshold'
                          ? 1
                          : numeric ? 0.01 : undefined}
                        className={inputClass}
                        value={variant[key]}
                        onChange={e =>
                          changeVariant(key, e.target.value)
                        }
                      />

                    </Field>

                  )
                })}

              </div>

              <label className="flex items-center gap-2">

                <input
                  type="checkbox"
                  checked={variant.active}
                  onChange={e =>
                    changeVariant('active', e.target.checked)
                  }
                />

                Active Variant

              </label>

              <div className="flex gap-3">

                <button
                  disabled={busy}
                  className={primaryButton}
                >
                  {variantId
                    ? 'Update Variant'
                    : 'Add Variant'}
                </button>

                <button
                  type="button"
                  className={secondaryButton}
                  onClick={() => {
                    setVariant(emptyVariant)
                    setVariantId(null)
                  }}
                >
                  Clear
                </button>

              </div>

            </form>

            <div className="overflow-x-auto mt-6">

              <table className="w-full text-sm text-left">

                <thead className="bg-slate-50">

                  <tr>

                    {[
                      'SKU', 'Size', 'Color',
                      'Price', 'Stock', 'Action',
                    ].map(h => (
                      <th key={h} className="p-3">{h}</th>
                    ))}

                  </tr>

                </thead>

                <tbody>

                  {variants.map(v => (

                    <tr key={v.id} className="border-b">

                      <td className="p-3">{v.sku}</td>
                      <td className="p-3">{v.size}</td>
                      <td className="p-3">{v.color}</td>

                      <td className="p-3">
                        {money(v.selling_price)}
                      </td>

                      <td className="p-3">
                        {v.available_stock}
                      </td>

                      <td className="p-3">

                        <button
                          onClick={() => editVariant(v)}
                          className="text-blue-600"
                        >
                          Edit
                        </button>

                      </td>

                    </tr>

                  ))}

                </tbody>

              </table>

            </div>

            <Link
              to="/admin/inventory"
              className="inline-block text-blue-600 mt-5"
            >
              Manage Inventory →
            </Link>

          </Panel>

        </>

      )}

    </div>
  )
}