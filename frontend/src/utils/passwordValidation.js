export const passwordRules = {

  required: 'Password is required',

  minLength: {
    value: 12,
    message: 'Use at least 12 characters',
  },

  validate: (value) =>
    new TextEncoder().encode(value).length <= 72
    || 'Password must not exceed 72 UTF-8 bytes',
}