export const formatPrice = (value) => {

  if (value == null) return '—'

  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2,
  }).format(Number(value))
}

export const calculateDiscount = (mrp, price) => {

  const original = Number(mrp)
  const selling = Number(price)

  if (original <= 0 || selling >= original) {
    return 0
  }

  return Math.round(
    ((original - selling) / original) * 100
  )
}

export const getErrorMessage = (error) => {

  return error.response?.data?.message
    || error.message
    || 'Something went wrong'
}