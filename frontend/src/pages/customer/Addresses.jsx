import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'

import { shoppingService } from '../../services/shoppingService'
import { getErrorMessage } from '../../utils/formatters'

import AddressForm from '../../components/customer/AddressForm'
import Loader from '../../components/common/Loader'

export default function Addresses() {

  const [addresses, setAddresses] = useState([])
  const [editing, setEditing] = useState(null)
  const [showForm, setShowForm] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const load = async () => {

    setLoading(true)
    setError('')

    try {

      setAddresses(
        await shoppingService.getAddresses()
      )

    } catch (error) {

      setError(getErrorMessage(error))

    } finally {

      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [])

  const save = async data => {

    try {

      setAddresses(
        await shoppingService.saveAddress(
          data, editing?.id
        )
      )

      setShowForm(false)
      setEditing(null)

      toast.success('Address saved')

    } catch (error) {

      toast.error(getErrorMessage(error))
    }
  }

  const remove = async id => {

    if (!window.confirm('Delete this address?')) return

    try {

      setAddresses(
        await shoppingService.deleteAddress(id)
      )

      toast.success('Address deleted')

    } catch (error) {

      toast.error(getErrorMessage(error))
    }
  }

  if (loading) return <Loader />

  return (

    <div className="page-container py-10 space-y-6">

      <div className="flex justify-between
        items-center gap-4">

        <h1 className="section-title">
          My Addresses
        </h1>

        <button
          onClick={() => {
            setEditing(null)
            setShowForm(true)
          }}
          className="btn-primary"
        >

          Add Address

        </button>

      </div>

      {error && (

        <div role="alert" className="text-red-600">

          {error}

          <button onClick={load} className="ml-3 underline">
            Retry
          </button>

        </div>

      )}

      {showForm && (

        <AddressForm
          key={editing?.id || 'new'}
          address={editing}
          onSave={save}
          onCancel={() => setShowForm(false)}
        />

      )}

      <div className="grid md:grid-cols-2
        lg:grid-cols-3 gap-5">

        {addresses.map(address => (

          <article
            key={address.id}
            className="border border-slate-200
              rounded-xl p-5 space-y-3"
          >

            <span className="text-xs bg-slate-100
              rounded px-2 py-1">

              {address.address_type}

            </span>

            <h3 className="font-bold">
              {address.full_name}
            </h3>

            <p>{address.phone}</p>

            <p className="text-slate-600 leading-6">

              {address.address_line1},
              {' '}{address.address_line2},
              {' '}{address.city},
              {' '}{address.state} -
              {' '}{address.postal_code}

            </p>

            <div className="flex gap-5">

              <button
                className="text-blue-600"
                onClick={() => {
                  setEditing(address)
                  setShowForm(true)
                }}
              >
                Edit
              </button>

              <button
                className="text-red-600"
                onClick={() => remove(address.id)}
              >
                Delete
              </button>

            </div>

          </article>

        ))}

      </div>

    </div>
  )
}