import { useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { CheckCircle2, MailCheck } from 'lucide-react'
import toast from 'react-hot-toast'

import AuthCard from '../../components/auth/AuthCard'

import {
  verifyEmail,
} from '../../services/accountSecurityService'

export default function VerifyEmail() {

  const location = useLocation()

  const token = new URLSearchParams(
    location.hash.slice(1)
  ).get('token')

  const [verified, setVerified] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const handleVerify = async () => {

    if (!token || loading) return

    setLoading(true)
    setError('')

    try {

      const data = await verifyEmail(token)

      setVerified(true)

      toast.success(data.message)

      window.history.replaceState(
        null,
        '',
        window.location.pathname
      )

    } catch (err) {

      setError(
        err.response?.data?.message
        || 'Email verification failed'
      )

    } finally {

      setLoading(false)
    }
  }

  return (
    <AuthCard
      title={verified
        ? 'Email Verified'
        : 'Verify Your Email'}
      description="Secure your ShopKart account."
    >

      <div className="text-center">

        {verified ? (

          <>
            <CheckCircle2
              size={64}
              className="mx-auto text-green-600"
            />

            <p className="mt-4 text-green-700">
              Your email has been verified.
              You can now login.
            </p>
          </>

        ) : (

          <>
            <MailCheck
              size={56}
              className="mx-auto text-blue-600"
            />

            {token ? (

              <button
                onClick={handleVerify}
                disabled={loading}
                className="w-full mt-6 bg-blue-600
                  text-white py-3 rounded-lg
                  disabled:opacity-50"
              >
                {loading
                  ? 'Verifying...'
                  : 'Verify Email Address'}
              </button>

            ) : (

              <p className="text-red-600 mt-4">
                Verification token is missing.
              </p>

            )}

            {error && (
              <p className="text-red-600 mt-4">
                {error}
              </p>
            )}

            <Link
              to="/resend-verification"
              className="block text-blue-600 mt-5"
            >
              Request a new verification link
            </Link>
          </>

        )}

      </div>

    </AuthCard>
  )
}