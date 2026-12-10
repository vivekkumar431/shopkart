import { Toaster } from 'react-hot-toast'

import AppRoutes from './routes/AppRoutes'
import AuthBootstrap from './components/common/AuthBootstrap'

export default function App() {
  return (
    <>
      <AuthBootstrap>
        <AppRoutes />
      </AuthBootstrap>

      <Toaster position="top-right" />
    </>
  )
}