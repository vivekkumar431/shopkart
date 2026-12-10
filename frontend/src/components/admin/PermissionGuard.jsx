import { useSelector } from "react-redux";
import { Navigate } from "react-router-dom";
export default function PermissionGuard({
  permission,
  children,
  redirect = false,
}) {
  const { permissions, permissionsStatus } = useSelector(
    (state) => state.admin,
  );
  if (permissionsStatus === "loading" || permissionsStatus === "idle") {
    return <p className="p-4">Loading permissions...</p>;
  }
  if (permissionsStatus === "failed") {
    return <p className="p-4">Unable to load permissions.</p>;
  }
  if (!permissions.includes(permission)) {
    return redirect ? <Navigate to="/admin/unauthorized" replace /> : null;
  }
  return children;
}
