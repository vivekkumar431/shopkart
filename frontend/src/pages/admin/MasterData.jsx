import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'

import { catalog } from '../../services/catalogService'

import {
  Panel, Field, PageHeading,
  inputClass, primaryButton, secondaryButton,
  slugify, errorMessage,
} from '../../components/admin/CatalogUI'

const initial = {
  name: '',
  slug: '',
  description: '',
  parentId: '',
  active: true,
}

export default function MasterData({ category = false }) {

  const [rows, setRows] = useState([])
  const [form, setForm] = useState(initial)
  const [editing, setEditing] = useState(null)
  const [busy, setBusy] = useState(false)
  const [loading, setLoading] = useState(true)

  const load = async () => {

    try {

      const data = category
        ? await catalog.categories()
        : await catalog.brands()

      setRows(data)

    } catch (error) {

      toast.error(errorMessage(error))

    } finally {

      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [category])

  const update = (key, value) =>
    setForm(previous => ({
      ...previous,
      [key]: value,
    }))

  const reset = () => {
    setEditing(null)
    setForm(initial)
  }

  const edit = (row) => {

    setEditing(row.id)

    setForm({
      name: row.name,
      slug: row.slug || '',
      description: row.description || '',
      parentId: row.parent_id || '',
      active: Boolean(row.active),
    })
  }

  const submit = async (event) => {

    event.preventDefault()
    setBusy(true)

    try {

      const body = {
        name: form.name.trim(),
        description: form.description,
        active: form.active,
      }

      if (category) {

        await catalog.saveCategory(editing, {
          ...body,
          slug: form.slug,
          parentId: form.parentId
            ? Number(form.parentId)
            : null,
        })

      } else {

        await catalog.saveBrand(editing, body)
      }

      toast.success('Saved successfully')
      reset()
      await load()

    } catch (error) {

      toast.error(errorMessage(error))

    } finally {

      setBusy(false)
    }
  }

  return (
    <div>

      <PageHeading
        title={category ? 'Categories' : 'Brands'}
        description="Manage your product catalog"
      />

      <div className="grid lg:grid-cols-3 gap-6">

        <Panel>

          <h2 className="font-semibold text-lg mb-5">
            {editing ? 'Edit' : 'Add'}
            {' '}
            {category ? 'Category' : 'Brand'}
          </h2>

          <form onSubmit={submit} className="space-y-4">

            <Field label="Name">

              <input
                required
                maxLength={150}
                className={inputClass}
                value={form.name}
                onChange={e => setForm({
                  ...form,
                  name: e.target.value,
                  slug: slugify(e.target.value),
                })}
              />

            </Field>

            {category && (

              <>

                <Field label="Slug">

                  <input
                    required
                    className={inputClass}
                    value={form.slug}
                    onChange={e =>
                      update('slug', e.target.value)
                    }
                  />

                </Field>

                <Field label="Parent Category">

                  <select
                    className={inputClass}
                    value={form.parentId}
                    onChange={e =>
                      update('parentId', e.target.value)
                    }
                  >

                    <option value="">
                      Main Category
                    </option>

                    {rows
                      .filter(row => row.id !== editing)
                      .map(row => (

                        <option key={row.id} value={row.id}>
                          {row.name}
                        </option>

                      ))}

                  </select>

                </Field>

              </>

            )}

            <Field label="Description">

              <textarea
                className={inputClass}
                rows={4}
                maxLength={2000}
                value={form.description}
                onChange={e =>
                  update('description', e.target.value)
                }
              />

            </Field>

            <label className="flex gap-2 items-center">

              <input
                type="checkbox"
                checked={form.active}
                onChange={e =>
                  update('active', e.target.checked)
                }
              />

              Active

            </label>

            <div className="flex gap-2">

              <button
                disabled={busy}
                className={primaryButton}
              >
                {busy ? 'Saving...' : 'Save'}
              </button>

              <button
                type="button"
                onClick={reset}
                className={secondaryButton}
              >
                Clear
              </button>

            </div>

          </form>

        </Panel>

        <div className="lg:col-span-2">

          <Panel>

            <div className="overflow-x-auto">

              <table className="w-full text-sm text-left">

                <thead className="bg-slate-50">

                  <tr>
                    <th className="p-3">Name</th>

                    {category && (
                      <th className="p-3">Parent</th>
                    )}

                    <th className="p-3">Status</th>
                    <th className="p-3">Action</th>
                  </tr>

                </thead>

                <tbody>

                  {rows.map(row => (

                    <tr
                      key={row.id}
                      className="border-b border-slate-100"
                    >

                      <td className="p-3 font-medium">
                        {row.name}
                      </td>

                      {category && (
                        <td className="p-3">
                          {row.parent_name || 'Main'}
                        </td>
                      )}

                      <td className="p-3">

                        <span className={
                          row.active
                            ? 'text-green-700'
                            : 'text-slate-500'
                        }>
                          {row.active ? 'Active' : 'Inactive'}
                        </span>

                      </td>

                      <td className="p-3">

                        <button
                          onClick={() => edit(row)}
                          className="text-blue-600"
                        >
                          Edit
                        </button>

                      </td>

                    </tr>

                  ))}

                </tbody>

              </table>

              {rows.length === 0 && (
                <p className="p-5 text-slate-500">
                  {loading ? 'Loading...' : 'No records found'}
                </p>
              )}

            </div>

          </Panel>

        </div>

      </div>

    </div>
  )
}