import { useForm } from 'react-hook-form'

export default function AddressForm({
  address,
  onSave,
  onCancel,
}) {

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({

    defaultValues: {

      fullName: address?.full_name || '',
      phone: address?.phone || '',
      addressLine1: address?.address_line1 || '',
      addressLine2: address?.address_line2 || '',
      city: address?.city || '',
      state: address?.state || '',
      postalCode: address?.postal_code || '',
      addressType: address?.address_type || 'HOME',
    },
  })

  const fields = [

    {
      name: 'fullName',
      label: 'Full Name',
      rules: { required: true, maxLength: 100 },
    },

    {
      name: 'phone',
      label: 'Mobile Number',
      rules: {
        required: true,
        pattern: /^[6-9][0-9]{9}$/,
      },
    },

    {
      name: 'addressLine1',
      label: 'House No. / Street',
      rules: { required: true, maxLength: 255 },
    },

    {
      name: 'addressLine2',
      label: 'Landmark / Area',
      rules: { maxLength: 255 },
    },

    {
      name: 'city',
      label: 'City',
      rules: { required: true, maxLength: 100 },
    },

    {
      name: 'state',
      label: 'State',
      rules: { required: true, maxLength: 100 },
    },

    {
      name: 'postalCode',
      label: 'PIN Code',
      rules: {
        required: true,
        pattern: /^[1-9][0-9]{5}$/,
      },
    },
  ]

  return (

    <form
      onSubmit={handleSubmit(onSave)}
      className="border border-slate-200
        rounded-xl p-6 space-y-5"
    >

      <h2 className="text-xl font-bold">

        {address ? 'Edit Address' : 'Add New Address'}

      </h2>

      <div className="grid sm:grid-cols-2 gap-4">

        {fields.map(field => (

          <label key={field.name} className="block">

            <span className="text-sm font-medium">
              {field.label}
            </span>

            <input
              className="form-input mt-2"
              {...register(field.name, field.rules)}
            />

            {errors[field.name] && (

              <span className="text-red-600 text-xs">
                Please enter a valid {field.label}
              </span>

            )}

          </label>

        ))}

        <label className="block">

          Country

          <input
            value="India"
            readOnly
            className="form-input mt-2"
          />

        </label>

      </div>

      <label className="block">

        Address Type

        <select
          {...register('addressType')}
          className="form-input mt-2"
        >

          <option value="HOME">Home</option>
          <option value="WORK">Work</option>
          <option value="OTHER">Other</option>

        </select>

      </label>

      <div className="flex gap-3">

        <button
          disabled={isSubmitting}
          className="btn-primary"
        >

          {isSubmitting ? 'Saving...' : 'Save Address'}

        </button>

        <button
          type="button"
          onClick={onCancel}
          className="btn-outline"
        >

          Cancel

        </button>

      </div>

    </form>
  )
}