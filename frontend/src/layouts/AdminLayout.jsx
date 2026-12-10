
import { useEffect, useState } from "react";
import {
  Outlet,
  NavLink,
  Link,
  useNavigate,
} from "react-router-dom";
import { useDispatch, useSelector } from "react-redux";

import {
  LayoutDashboard,
  Package,
  Layers,
  Tag,
  Warehouse,
  ShoppingBag,
  Truck,
  RotateCcw,
  Users,
  UserCog,
  ShieldCheck,
  TicketPercent,
  Settings,
  ClipboardList,
  Menu,
  X,
  LogOut,
  ExternalLink,
  BarChart3,
  CreditCard,
  Image,
  FileText,
  Headphones,
} from "lucide-react";

import {
  fetchPermissions,
  clearAdmin,
} from "../features/admin/adminSlice";

import { clearCredentials } from "../features/auth/authSlice";
import { clearCart } from "../features/cart/cartSlice";
import { logoutUser } from "../services/authService";

import toast from "react-hot-toast";
import NotificationBell from "../components/common/NotificationBell";

// Admin Sidebar Navigation
const navigation = [
  ["Dashboard", "", LayoutDashboard, "DASHBOARD_READ"],
  ["Products", "products", Package, "PRODUCT_READ"],
  ["Categories", "categories", Layers, "PRODUCT_READ"],
  ["Brands", "brands", Tag, "PRODUCT_READ"],
  ["Inventory", "inventory", Warehouse, "INVENTORY_MANAGE"],
  ["Orders", "orders", ShoppingBag, "ORDER_READ"],
  ["Shipments", "shipments", Truck, "ORDER_UPDATE"],
  ["Returns & Refunds", "returns", RotateCcw, "REFUND_MANAGE"],
  ["Refunds", "refunds", RotateCcw, "REFUND_MANAGE"],
  ["Customers", "customers", Users, "CUSTOMER_READ"],
  ["Coupons", "coupons", TicketPercent, "COUPON_READ"],

  // Reports & Analytics
  [
    "Reports & Analytics",
    "reports",
    BarChart3,
    "REPORT_READ",
  ],

  // Payment Reconciliation
  [
    "Payment Reconciliation",
    "reconciliation",
    CreditCard,
    "PAYMENT_RECONCILE",
  ],

  // Banner Management
  [
    "Banner Management",
    "banners",
    Image,
    "CMS_READ",
  ],

  // CMS Pages
  [
    "CMS Pages",
    "cms",
    FileText,
    "CMS_READ",
  ],

  // Support Tickets
  [
    "Support Tickets",
    "support",
    Headphones,
    "SUPPORT_READ",
  ],

  ["Staff", "staff", UserCog, "STAFF_MANAGE"],
  ["Roles & Permissions", "roles", ShieldCheck, "ROLE_MANAGE"],
  ["Store Settings", "settings", Settings, "SETTINGS_READ"],
  ["Audit Logs", "audit-logs", ClipboardList, "AUDIT_READ"],
];

export default function AdminLayout() {
  const [open, setOpen] = useState(false);

  const dispatch = useDispatch();
  const navigate = useNavigate();

  const user = useSelector((state) => state.auth.user);

  const {
    permissions = [],
    permissionsStatus,
  } = useSelector((state) => state.admin);

  const userId = user?.id;

  // Fetch admin permissions
  useEffect(() => {
    dispatch(fetchPermissions());
  }, [dispatch, userId]);

  // Logout functionality
  async function logout() {
    try {
      await logoutUser();

      dispatch(clearAdmin());
      dispatch(clearCredentials());
      dispatch(clearCart());

      navigate("/admin/login", { replace: true });
    } catch {
      toast.error("Logout failed. Please try again.");
    }
  }

  return (
    <div className="min-h-screen bg-slate-100">

      {/* Mobile Sidebar Overlay */}
      {open && (
        <button
          type="button"
          aria-label="Close sidebar"
          className="fixed inset-0 z-40 bg-black/50 lg:hidden"
          onClick={() => setOpen(false)}
        />
      )}

      {/* Admin Sidebar */}
      <aside
        className={`
          fixed inset-y-0 left-0 z-50 flex w-64
          flex-col bg-slate-900 text-white
          transition-transform duration-300
          lg:translate-x-0
          ${open ? "translate-x-0" : "-translate-x-full"}
        `}
      >

        {/* Sidebar Logo */}
        <div className="flex items-center justify-between border-b border-slate-700 p-5">
          <div>
            <h1 className="text-2xl font-bold">
              Shop<span className="text-blue-400">Kart</span>
            </h1>

            <p className="text-xs text-slate-400">
              ADMIN CONSOLE
            </p>
          </div>

          <button
            type="button"
            aria-label="Close menu"
            className="lg:hidden"
            onClick={() => setOpen(false)}
          >
            <X />
          </button>
        </div>

        {/* Permission-Based Sidebar Navigation */}
        <nav className="flex-1 space-y-1 overflow-y-auto p-3">
          {navigation
            .filter((item) => permissions.includes(item[3]))
            .map(([name, path, Icon]) => (
              <NavLink
                key={name}
                to={path ? `/admin/${path}` : "/admin"}
                end={!path}
                onClick={() => setOpen(false)}
                className={({ isActive }) =>
                  `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm ${
                    isActive
                      ? "bg-blue-600 text-white"
                      : "text-slate-300 hover:bg-slate-800"
                  }`
                }
              >
                <Icon size={18} />
                {name}
              </NavLink>
            ))}
        </nav>

        {/* Sidebar Footer */}
        <div className="border-t border-slate-700 p-4">

          {/* View Store */}
          <Link
            to="/"
            className="mb-3 flex items-center gap-3 text-sm text-slate-300"
          >
            <ExternalLink size={17} />
            View Store
          </Link>

          {/* Logout Button */}
          <button
            type="button"
            onClick={logout}
            className="flex w-full items-center gap-3 rounded-lg p-2 text-sm text-red-300 hover:bg-slate-800"
          >
            <LogOut size={18} />
            Logout
          </button>
        </div>
      </aside>

      {/* Main Admin Layout */}
      <div className="lg:ml-64">

        {/* Admin Header */}
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b bg-white px-4 md:px-6">

          {/* Header Left Section */}
          <div className="flex items-center gap-3">

            {/* Mobile Menu Button */}
            <button
              type="button"
              aria-label="Open menu"
              className="lg:hidden"
              onClick={() => setOpen(true)}
            >
              <Menu />
            </button>

            <span className="font-semibold text-slate-800">
              Admin Portal
            </span>
          </div>

          {/* Header Right Section */}
          <div className="flex items-center gap-3">

            {/* Notification Bell */}
            <NotificationBell />

            {/* User Information */}
            <div className="hidden text-right sm:block">
              <p className="text-sm font-semibold">
                {user?.fullName}
              </p>

              <p className="text-xs text-slate-500">
                {user?.roles?.includes("ROLE_ADMIN")
                  ? "Administrator"
                  : "Staff"}
              </p>
            </div>

            {/* User Avatar */}
            <div className="flex h-10 w-10 items-center justify-center rounded-full bg-blue-100 font-bold text-blue-700">
              {user?.fullName?.charAt(0) || "A"}
            </div>
          </div>
        </header>

        {/* Main Page Content */}
        <main className="p-4 md:p-6">
          {permissionsStatus === "succeeded" ? (
            <Outlet />
          ) : permissionsStatus === "failed" ? (
            <div>
              <p>Unable to load admin permissions.</p>

              <button
                type="button"
                onClick={() => dispatch(fetchPermissions())}
                className="mt-3 text-blue-600"
              >
                Retry
              </button>
            </div>
          ) : (
            <p>Loading admin portal...</p>
          )}
        </main>
      </div>
    </div>
  );
}
