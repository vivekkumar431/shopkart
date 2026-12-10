import { useSelector, useDispatch } from "react-redux";
import { useNavigate } from "react-router-dom";
import { UserRound, LogOut } from "lucide-react";
import toast from "react-hot-toast";
import { Link } from "react-router-dom";

import { logoutUser } from "../../services/authService";
import { clearCredentials } from "../../features/auth/authSlice";
import { clearCart } from "../../features/cart/cartSlice";
import { clearOrders } from '../../features/order/orderSlice'

export default function Profile() {
  const user = useSelector((state) => state.auth.user);

  const dispatch = useDispatch();
  const navigate = useNavigate();

  const handleLogout = async () => {
    try {
      await logoutUser();

      dispatch(clearCredentials());
      dispatch(clearCart());
      dispatch(clearOrders())

      toast.success("Logged out successfully");

      navigate("/login", { replace: true });
    } catch {
      toast.error("Logout failed. Please try again.");
    }
  };

  return (
    <div className="max-w-4xl mx-auto px-6 py-12">
      <h1 className="text-3xl font-bold mb-8">My Account</h1>

      <div
        className="bg-white rounded-xl border
        border-slate-200 p-8"
      >
        <div className="flex items-center gap-5">
          <div className="bg-blue-100 rounded-full p-5">
            <UserRound size={40} className="text-blue-600" />
          </div>

          <div>
            <h2 className="text-2xl font-bold">{user.fullName}</h2>

            <p className="text-slate-500">{user.email}</p>
          </div>
        </div>

        <div className="grid sm:grid-cols-2 gap-6 mt-8">
          <div>
            <p className="text-slate-500">Full Name</p>
            <p className="font-medium">{user.fullName}</p>
          </div>

          <div>
            <p className="text-slate-500">Email</p>
            <p className="font-medium">{user.email}</p>
          </div>

          <div>
            <p className="text-slate-500">Phone Number</p>
            <p className="font-medium">{user.phone || "Not provided"}</p>
          </div>

          <div>
            <p className="text-slate-500">Email Status</p>
            <p className="font-medium">
              {user.emailVerified ? "Verified" : "Not verified"}
            </p>
          </div>
        </div>
        <Link
          to="/account/change-password"
          className="inline-block mt-8
    bg-blue-50 text-blue-600
    px-5 py-3 rounded-lg font-medium"
        >
          Change Password
        </Link>
        <Link to="/account/addresses" className="btn-outline inline-block">
          Manage Addresses
        </Link>

        <button
          onClick={handleLogout}
          className="mt-8 bg-red-50 text-red-600
            px-5 py-3 rounded-lg flex items-center gap-2"
        >
          <LogOut size={18} />
          Logout
        </button>
      </div>
    </div>
  );
}
