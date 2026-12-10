import { AlertCircle } from 'lucide-react'

export default function ErrorState({
  message,
  onRetry,
}) {

  return (

    <div
      role="alert"
      className="text-center py-16 px-4"
    >

      <AlertCircle
        size={48}
        className="mx-auto text-red-500 mb-4"
      />

      <h2 className="text-xl font-semibold">
        Something went wrong
      </h2>

      <p className="text-slate-500 my-4">
        {message}
      </p>

      {onRetry && (

        <button
          onClick={onRetry}
          className="btn-primary"
        >
          Try Again
        </button>

      )}

    </div>
  )
}