import { useState } from 'react'
import { Eye, EyeOff } from 'lucide-react'

export default function PasswordField({
  label,
  name,
  registration,
  error,
  autoComplete = 'new-password',
}) {

  const [visible, setVisible] = useState(false)

  return (
    <div>

      <label
        htmlFor={name}
        className="block font-medium mb-2"
      >
        {label}
      </label>

      <div className="relative">

        <input
          id={name}
          type={visible ? 'text' : 'password'}
          autoComplete={autoComplete}
          className="w-full border border-slate-300
            rounded-lg px-4 py-3 pr-12 outline-none
            focus:ring-2 focus:ring-blue-500"
          {...registration}
        />

        <button
          type="button"
          aria-label={
            visible ? 'Hide password' : 'Show password'
          }
          onClick={() => setVisible(!visible)}
          className="absolute right-4 top-3.5
            text-slate-500"
        >

          {visible ? <EyeOff /> : <Eye />}

        </button>

      </div>

      {error && (
        <p className="text-red-600 text-sm mt-1">
          {error}
        </p>
      )}

    </div>
  )
}