import { useForm } from 'react-hook-form'
import { useDispatch } from 'react-redux'
import { useNavigate } from 'react-router-dom'
import toast from 'react-hot-toast'

import AuthCard from '../../components/auth/AuthCard'
import PasswordField from '../../components/auth/PasswordField'

import {
  passwordRules,
} from '../../utils/passwordValidation'

import {
  changePassword,
} from '../../services/accountSecurityService'

import {
  clearCredentials,
} from '../../features/auth/authSlice'

import {
  clearCart,
} from '../../features/cart/cartSlice'

export default function ChangePassword() {

  const dispatch = useDispatch()
  const navigate = useNavigate()

  const {
    register,
    watch,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm()

  const onSubmit = async (values) => {

    try {

      const data = await changePassword(
        values.currentPassword,
        values.newPassword
      )

      dispatch(clearCredentials())
      dispatch(clearCart())

      toast.success(data.message)

      navigate('/login', { replace: true })

    } catch (error) {

      toast.error(
        error.response?.data?.message
        || 'Unable to change password'
      )
    }
  }

  return (
    <AuthCard
      title="Change Password"
      description="Update your account password securely."
    >

      <form
        onSubmit={handleSubmit(onSubmit)}
        className="space-y-5"
      >

        <PasswordField
          name="currentPassword"
          label="Current Password"
          autoComplete="current-password"
          registration={register(
            'currentPassword',
            {
              required: 'Current password is required',
              maxLength: 72,
            }
          )}
          error={errors.currentPassword?.message}
        />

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

        <div className="bg-amber-50
          border border-amber-200
          rounded-lg p-3 text-sm text-amber-800">

          Changing your password will sign you out
          of existing sessions.

        </div>

        <button
          type="submit"
          disabled={isSubmitting}
          className="w-full bg-blue-600
            text-white rounded-lg py-3
            font-semibold disabled:opacity-50"
        >
          {isSubmitting
            ? 'Changing Password...'
            : 'Change Password'}
        </button>

      </form>

    </AuthCard>
  )
}