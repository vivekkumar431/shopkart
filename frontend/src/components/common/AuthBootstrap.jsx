import { useEffect } from 'react'
import { useSelector } from 'react-redux'
import { LoaderCircle } from 'lucide-react'

import { refreshSession } from '../../services/api'

export default function AuthBootstrap({ children }) {
  const initialized = useSelector(
    (state) => state.auth.initialized
  )

  useEffect(() => {
    if (!initialized) {
      refreshSession().catch(() => {
        // No valid session: continue as a guest.
      })
    }
  }, [initialized])

  if (!initialized) {
    return (
      <div className="min-h-screen flex items-center
        justify-center bg-slate-50">

        <LoaderCircle
          size={36}
          className="animate-spin text-blue-600"
        />

      </div>
    )
  }

  return children
}