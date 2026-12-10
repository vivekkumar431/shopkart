import { useForm } from 'react-hook-form'
import { useDispatch } from 'react-redux'
import {
  Link,
  useLocation,
  useNavigate,
} from 'react-router-dom'

import toast from 'react-hot-toast'

import AuthCard from '../../components/auth/AuthCard'
import PasswordField from '../../components/auth/PasswordField'

import {
  passwordRules,
} from '../../utils/passwordValidation'

import {
  resetPassword,
} from '../../services/accountSecurityService'

import {
  clearCredentials,
} from '../../features/auth/authSlice'

import {
  clearCart,
} from '../../features/cart/cartSlice'

export default function ResetPassword() {

  const location = useLocation()
  const navigate = useNavigate()
  const dispatch = useDispatch()

  const token = new URLSearchParams(
    location.hash.slice(1)
  ).get('token')

  const {
    register,
    watch,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm()

  const onSubmit = async (values) => {

    try {

      const data = await resetPassword(
        token,
        values.newPassword
      )

      dispatch(clearCredentials())
      dispatch(clearCart())

      toast.success(data.message)

      navigate('/login', { replace: true })

    } catch (error) {

      toast.error(
        error.response?.data?.message
        || 'Password reset failed'
      )
    }
  }

  return (
    <AuthCard
      title="Reset Password"
      description="Create a new secure password."
    >

      {!token ? (

        <div className="text-center">

          <p className="text-red-600">
            Invalid or missing reset token.
          </p>

          <Link
            to="/forgot-password"
            className="block text-blue-600 mt-4"
          >
            Request a new reset link
          </Link>

        </div>

      ) : (

        <form
          onSubmit={handleSubmit(onSubmit)}
          className="space-y-5"
        >

          <PasswordField
            name="newPassword"
            label="New Password"
            registration={register(
              'newPassword',
              passwordRules
            )}
            error={errors.newPassword?.message}
          />

          <PasswordField
            name="confirmPassword"
            label="Confirm New Password"
            registration={register(
              'confirmPassword',
              {
                required: 'Confirm your password',

                validate: (value) =>
                  value === watch('newPassword')
                  || 'Passwords do not match',
              }
            )}
            error={errors.confirmPassword?.message}
          />

          <p className="text-sm text-slate-500">
            Use at least 12 characters.
            Choose a unique password.
          </p>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full bg-blue-600
              hover:bg-blue-700 text-white
              rounded-lg py-3 font-semibold
              disabled:opacity-50"
          >
            {isSubmitting
              ? 'Updating Password...'
              : 'Reset Password'}
          </button>

        </form>

      )}

    </AuthCard>
  )
}