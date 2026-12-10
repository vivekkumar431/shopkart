import { LoaderCircle } from 'lucide-react'

export default function Loader({
  message = 'Loading...',
}) {

  return (

    <div
      role="status"
      className="flex flex-col items-center
        justify-center py-20 gap-4"
    >

      <LoaderCircle
        size={40}
        className="animate-spin text-blue-600"
      />

      <p className="text-slate-500">
        {message}
      </p>

    </div>
  )
}