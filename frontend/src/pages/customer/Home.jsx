import { Link } from 'react-router-dom'

import {
  ShoppingBag,
  PackageCheck,
  UserRound,
  ShieldCheck,
} from 'lucide-react'

import HeroBanner from '../../components/customer/HeroBanner'
import HomeBanners from "../../components/customer/HomeBanners";


import CategorySection from
  '../../components/customer/CategorySection'

import FeaturedProducts from
  '../../components/customer/FeaturedProducts'

const features = [

  {
    icon: ShoppingBag,
    title: 'Wide Collection',
    text: 'Explore our product catalog',
  },

  {
    icon: PackageCheck,
    title: 'Product Availability',
    text: 'Check stock before shopping',
  },

  {
    icon: ShieldCheck,
    title: 'Account Security',
    text: 'Protected customer accounts',
  },

  {
    icon: UserRound,
    title: 'Easy Shopping',
    text: 'Browse products in one place',
  },
]

export default function Home() {

  return (

    <div className="page-container pt-6">

      <HeroBanner />
      <HomeBanners />

      <CategorySection />

      <FeaturedProducts />

      <section className="bg-slate-900 text-white
        rounded-2xl p-8 md:p-12 text-center my-10">

        <p className="text-blue-300 font-semibold">
          DISCOVER MORE
        </p>

        <h2 className="text-3xl md:text-4xl
          font-bold my-5">

          Find something you'll love

        </h2>

        <p className="text-slate-300 mb-8">

          Explore our complete collection of products.

        </p>

        <Link
          to="/products"
          className="btn-primary inline-block"
        >

          Explore All Products

        </Link>

      </section>

      <section className="grid grid-cols-2
        lg:grid-cols-4 gap-6 py-10">

        {features.map(feature => {

          const Icon = feature.icon

          return (

            <div
              key={feature.title}
              className="text-center p-5
                border border-slate-200 rounded-xl"
            >

              <Icon
                size={32}
                className="mx-auto text-blue-600 mb-4"
              />

              <h3 className="font-semibold">
                {feature.title}
              </h3>

              <p className="text-sm text-slate-500 mt-2">
                {feature.text}
              </p>

            </div>

          )
        })}

      </section>

    </div>
  )
}