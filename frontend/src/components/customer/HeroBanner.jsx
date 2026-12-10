import { useState } from 'react'
import { Link } from 'react-router-dom'

import {
  ArrowRight,
  ChevronLeft,
  ChevronRight,
  ShoppingBag,
} from 'lucide-react'

const banners = [

  {
    title: 'Everything you love. All in one place.',
    subtitle: 'Discover our latest product collections.',
    label: 'NEW COLLECTION',
    color: 'from-blue-100 to-indigo-50',
    link: '/products',
  },

  {
    title: 'Find your everyday favorites.',
    subtitle: 'Explore quality products for your lifestyle.',
    label: 'SHOP THE COLLECTION',
    color: 'from-orange-100 to-amber-50',
    link: '/products?sort=latest',
  },

  {
    title: 'Great products. Great prices.',
    subtitle: 'Browse products that fit your budget.',
    label: 'EXPLORE MORE',
    color: 'from-emerald-100 to-teal-50',
    link: '/products?sort=price_asc',
  },
]

export default function HeroBanner() {

  const [index, setIndex] = useState(0)

  const banner = banners[index]

  const previous = () => {

    setIndex(
      value => (value - 1 + banners.length) % banners.length
    )
  }

  const next = () => {

    setIndex(
      value => (value + 1) % banners.length
    )
  }

  return (

    <section
      aria-label="Featured collections"
      className={`relative overflow-hidden rounded-2xl
        bg-gradient-to-r ${banner.color}`}
    >

      <div className="grid md:grid-cols-2
        items-center min-h-[400px] p-10 md:p-16 gap-8">

        <div className="space-y-6">

          <p className="text-blue-700 font-bold
            tracking-widest text-sm">

            {banner.label}

          </p>

          <h1 className="text-4xl md:text-5xl
            xl:text-6xl font-bold leading-tight">

            {banner.title}

          </h1>

          <p className="text-slate-600 text-lg">

            {banner.subtitle}

          </p>

          <Link
            to={banner.link}
            className="btn-primary inline-flex
              items-center gap-3"
          >

            Shop Now

            <ArrowRight size={20} />

          </Link>

        </div>

        <div className="hidden md:flex
          justify-center items-center">

          <div className="relative rounded-full
            bg-white/60 w-64 h-64 lg:w-80 lg:h-80
            flex items-center justify-center">

            <ShoppingBag
              size={150}
              strokeWidth={1}
              className="text-blue-600"
            />

          </div>

        </div>

      </div>

      <button
        aria-label="Previous banner"
        onClick={previous}
        className="absolute left-2 top-1/2
          -translate-y-1/2 bg-white rounded-full
          shadow p-2"
      >

        <ChevronLeft />

      </button>

      <button
        aria-label="Next banner"
        onClick={next}
        className="absolute right-2 top-1/2
          -translate-y-1/2 bg-white rounded-full
          shadow p-2"
      >

        <ChevronRight />

      </button>

      <div className="flex justify-center gap-2 pb-5">

        {banners.map((_, i) => (

          <button
            key={i}
            aria-label={`Show banner ${i + 1}`}
            aria-pressed={i === index}
            onClick={() => setIndex(i)}
            className={`h-2 rounded-full transition-all ${
              i === index
                ? 'w-8 bg-blue-600'
                : 'w-2 bg-slate-400'
            }`}
          />

        ))}

      </div>

    </section>
  )
}