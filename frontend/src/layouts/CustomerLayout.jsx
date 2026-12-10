import { useEffect } from 'react'
import { Outlet, useLocation } from 'react-router-dom'
import { useDispatch } from 'react-redux'

import Navbar from '../components/customer/Navbar'
import Footer from '../components/customer/Footer'
import useShoppingSync from '../hooks/useShoppingSync'

import {
  fetchCatalog,
} from '../features/product/productSlice'

export default function CustomerLayout() {

  const dispatch = useDispatch()

  const { pathname } = useLocation()

  useEffect(() => {

    dispatch(fetchCatalog())

  }, [dispatch])
  useShoppingSync()

  useEffect(() => {

    window.scrollTo(0, 0)

  }, [pathname])

  return (

    <div className="min-h-screen flex flex-col">

      <Navbar />

      <main className="flex-1">

        <Outlet />

      </main>

      <Footer />

    </div>
  )
}