let loadingPromise = null

export default function loadRazorpay() {

  if (window.Razorpay) {
    return Promise.resolve(window.Razorpay)
  }

  if (loadingPromise) {
    return loadingPromise
  }

  loadingPromise = new Promise((resolve, reject) => {

    const script = document.createElement('script')

    script.src =
      'https://checkout.razorpay.com/v1/checkout.js'

    script.async = true

    script.onload = () => {

      if (window.Razorpay) {

        resolve(window.Razorpay)

      } else {

        loadingPromise = null
        script.remove()

        reject(new Error(
          'Razorpay is unavailable'
        ))
      }
    }

    script.onerror = () => {

      loadingPromise = null
      script.remove()

      reject(new Error(
        'Unable to load payment gateway'
      ))
    }

    document.body.appendChild(script)
  })

  return loadingPromise
}