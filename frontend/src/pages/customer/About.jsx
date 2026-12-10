import { ShoppingBag } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function About() {

  return (

    <div className="page-container py-16">

      <div className="max-w-3xl mx-auto text-center">

        <ShoppingBag
          size={64}
          className="mx-auto text-blue-600 mb-6"
        />

        <h1 className="text-4xl font-bold mb-6">

          About ShopKart

        </h1>

        <p className="text-slate-600 leading-8 text-lg">

          ShopKart is an online shopping platform
          designed to help customers discover and
          explore products across multiple categories.

          Our goal is to provide a simple, convenient
          and user-friendly shopping experience.

        </p>

        <Link
          to="/products"
          className="btn-primary inline-block mt-8"
        >

          Explore Products

        </Link>

      </div>

    </div>
  )
}