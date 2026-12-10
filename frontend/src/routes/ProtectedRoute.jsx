import { useSelector } from 'react-redux'
import { Navigate, Outlet } from 'react-router-dom'

export default function ProtectedRoute({
  roles = [],
  loginPath = '/login',
}) {
  const { isAuthenticated, user } = useSelector(
    (state) => state.auth
  )

  if (!isAuthenticated) {
    return <Navigate to={loginPath} replace />
  }

  if (
    roles.length > 0 &&
    !roles.some((role) => user?.roles.includes(role))
  ) {
    return <Navigate to="/unauthorized" replace />
  }

  return <Outlet />
}