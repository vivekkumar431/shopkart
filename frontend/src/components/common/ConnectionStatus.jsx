
import { useEffect, useState } from 'react'
import {
  CheckCircle2,
  XCircle,
  LoaderCircle,
  Server,
  Database,
} from 'lucide-react'

import { getHealthStatus }
  from '../../services/healthService'

const ConnectionStatus = () => {

  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {

    const controller = new AbortController()

    const checkConnection = async () => {

      try {

        const result = await getHealthStatus(
          controller.signal
        )

        if (!controller.signal.aborted) {
          setData(result)
        }

      } catch (err) {

        if (!controller.signal.aborted) {
          setError(
            err.response?.data?.message ||
            'Unable to connect to Spring Boot backend.'
          )
        }

      } finally {

        if (!controller.signal.aborted) {
          setLoading(false)
        }

      }
    }

    checkConnection()

    return () => controller.abort()

  }, [])

  return (
    <div className="max-w-7xl mx-auto px-6 py-8">

      <div className="bg-white border border-slate-200
        rounded-xl p-6 shadow-sm">

        <h2 className="text-xl font-bold mb-5">
          System Connection Status
        </h2>

        {loading && (
          <div className="flex items-center gap-2 text-blue-600">
            <LoaderCircle className="animate-spin" />
            Checking connection...
          </div>
        )}

        {!loading && error && (
          <div className="flex items-center gap-3
            text-red-600 bg-red-50 p-4 rounded-lg">
            <XCircle size={24} />
            <p>{error}</p>
          </div>
        )}

        {!loading && data && (
          <div className="grid md:grid-cols-2 gap-4">

            <div className="border border-green-200
              bg-green-50 rounded-lg p-4">

              <div className="flex items-center gap-3">
                <Server className="text-green-600" />

                <div className="flex-1">
                  <h3 className="font-semibold">
                    Spring Boot Backend
                  </h3>
                  <p className="text-green-700 text-sm">
                    {data.status}
                  </p>
                </div>

                <CheckCircle2 className="text-green-600" />
              </div>
            </div>

            <div className="border border-green-200
              bg-green-50 rounded-lg p-4">

              <div className="flex items-center gap-3">
                <Database className="text-green-600" />

                <div className="flex-1">
                  <h3 className="font-semibold">
                    MySQL Database
                  </h3>
                  <p className="text-green-700 text-sm">
                    {data.database}
                  </p>
                </div>

                <CheckCircle2 className="text-green-600" />
              </div>
            </div>

            <p className="md:col-span-2 text-slate-500 text-sm">
              {data.message}
            </p>

          </div>
        )}

      </div>
    </div>
  )
}

export default ConnectionStatus
