import { ShoppingBag } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function AuthCard({
  title,
  description,
  children,
}) {

  return (
    <div className="min-h-[80vh] flex items-center
      justify-center bg-slate-50 px-4 py-12">

      <div className="w-full max-w-md bg-white
        rounded-2xl border border-slate-200
        shadow-sm p-8">

        <div className="text-center mb-8">

          <ShoppingBag
            size={44}
            className="mx-auto text-blue-600"
          />

          <h1 className="text-3xl font-bold mt-4">
            {title}
          </h1>

          <p className="text-slate-500 mt-3">
            {description}
          </p>

        </div>

        {children}

        <Link
          to="/login"
          className="block text-center
            text-blue-600 font-medium mt-6"
        >
          Back to Login
        </Link>

      </div>

    </div>
  )
}