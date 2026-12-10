import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { MailCheck } from 'lucide-react'
import toast from 'react-hot-toast'

import AuthCard from '../../components/auth/AuthCard'

import {
  forgotPassword,
  resendVerification,
} from '../../services/accountSecurityService'

export default function ForgotPassword({
  verification = false,
}) {

  const [submitted, setSubmitted] = useState(false)

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm()

  const onSubmit = async ({ email }) => {

    try {

      const request = verification
        ? resendVerification
        : forgotPassword

      const data = await request(email)

      setSubmitted(true)

      toast.success(data.message)

    } catch (error) {

      toast.error(
        error.response?.data?.message
        || 'Unable to process request'
      )
    }
  }

  return (
    <AuthCard
      title={verification
        ? 'Resend Verification'
        : 'Forgot Password'}
      description={
        verification
          ? 'Request a new email verification link.'
          : 'Enter your email to reset your password.'
      }
    >

      {submitted ? (

        <div className="text-center">

          <MailCheck
            size={56}
            className="mx-auto text-green-600"
          />

          <h2 className="font-bold text-xl mt-4">
            Check Your Email
          </h2>

          <p className="text-slate-500 mt-3">
            If your account is eligible, you will
            receive an email shortly.
            Please check your spam folder too.
          </p>

          <button
            type="button"
            onClick={() => setSubmitted(false)}
            className="text-blue-600 mt-6"
          >
            Use another email
          </button>

        </div>

      ) : (

        <form
          onSubmit={handleSubmit(onSubmit)}
          className="space-y-5"
        >

          <div>

            <label
              htmlFor="email"
              className="font-medium"
            >
              Email Address
            </label>

            <input
              id="email"
              type="email"
              autoComplete="email"
              placeholder="Enter your email"
              className="w-full mt-2 border
                border-slate-300 rounded-lg
                px-4 py-3 outline-none
                focus:ring-2 focus:ring-blue-500"
              {...register('email', {
                required: 'Email is required',
                maxLength: 150,
              })}
            />

            <p className="text-red-600 text-sm mt-1">
              {errors.email?.message}
            </p>

          </div>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full bg-blue-600
              hover:bg-blue-700 text-white
              rounded-lg py-3 font-semibold
              disabled:opacity-50"
          >

            {isSubmitting
              ? 'Sending...'
              : verification
                ? 'Send Verification Link'
                : 'Send Reset Link'}

          </button>

        </form>

      )}

    </AuthCard>
  )
}