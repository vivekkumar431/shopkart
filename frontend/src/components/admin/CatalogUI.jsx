export const inputClass =
  'w-full border border-slate-300 rounded-lg ' +
  'px-3 py-2.5 bg-white outline-none ' +
  'focus:ring-2 focus:ring-blue-500'

export const primaryButton =
  'bg-blue-600 hover:bg-blue-700 text-white ' +
  'rounded-lg px-4 py-2.5 font-medium ' +
  'disabled:opacity-50'

export const secondaryButton =
  'border border-slate-300 rounded-lg ' +
  'px-4 py-2 hover:bg-slate-100 disabled:opacity-50'

export const slugify = (value) =>
  value.toLowerCase()
    .trim()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '')

export const money = (value) =>
  value == null
    ? '—'
    : new Intl.NumberFormat('en-IN', {
        style: 'currency',
        currency: 'INR',
      }).format(value)

export const errorMessage = (error) =>
  error.response?.data?.message
  || error.message
  || 'Something went wrong'

export function Panel({ children }) {

  return (
    <div className="bg-white border border-slate-200
      rounded-xl p-5 shadow-sm">
      {children}
    </div>
  )
}

export function Field({ label, children }) {

  return (
    <label className="block space-y-2">

      <span className="text-sm font-medium text-slate-700">
        {label}
      </span>

      {children}

    </label>
  )
}

export function PageHeading({ title, description, action }) {

  return (
    <div className="flex flex-wrap items-center
      justify-between gap-4 mb-6">

      <div>

        <h1 className="text-2xl font-bold text-slate-900">
          {title}
        </h1>

        <p className="text-slate-500 mt-1">
          {description}
        </p>

      </div>

      {action}

    </div>
  )
}