import { Routes, Route, Link } from "react-router-dom";

// =====================================================
// 1. LAYOUTS
// =====================================================

import CustomerLayout from "../layouts/CustomerLayout";
import AdminLayout from "../layouts/AdminLayout";

// =====================================================
// 2. ROUTE PROTECTION
// =====================================================

import ProtectedRoute from "./ProtectedRoute";
import PermissionGuard from "../components/admin/PermissionGuard";

// =====================================================
// 3. AUTHENTICATION PAGES
// =====================================================

import Login from "../pages/auth/Login";
import Register from "../pages/auth/Register";
import VerifyEmail from "../pages/auth/VerifyEmail";
import ForgotPassword from "../pages/auth/ForgotPassword";
import ResetPassword from "../pages/auth/ResetPassword";
import ResendVerification from "../pages/auth/ResendVerification";

// =====================================================
// 4. CUSTOMER PAGES
// =====================================================

import Home from "../pages/customer/Home";
import Profile from "../pages/customer/Profile";
import ChangePassword from "../pages/customer/ChangePassword";

import CustomerProducts from "../pages/customer/Products";
import ProductDetails from "../pages/customer/ProductDetails";
import About from "../pages/customer/About";

import Cart from "../pages/customer/Cart";
import Wishlist from "../pages/customer/Wishlist";
import Addresses from "../pages/customer/Addresses";

import Checkout from "../pages/customer/Checkout";
import Payment from "../pages/customer/Payment";
import OrderConfirmation from "../pages/customer/OrderConfirmation";

import MyOrders from "../pages/customer/MyOrders";
import OrderDetails from "../pages/customer/OrderDetails";
import ReturnRequest from "../pages/customer/ReturnRequest";
import Notifications from "../pages/customer/Notifications";
import CmsPage from "../pages/customer/CmsPage";
import Support from "../pages/customer/Support";

// =====================================================
// 5. ADMIN PAGES
// =====================================================

import Dashboard from "../pages/admin/Dashboard";

import Products from "../pages/admin/Products";
import ProductForm from "../pages/admin/ProductForm";
import Categories from "../pages/admin/Categories";
import Brands from "../pages/admin/Brands";
import Inventory from "../pages/admin/Inventory";

import AdminOrders from "../pages/admin/Orders";
import AdminOrderDetails from "../pages/admin/AdminOrderDetails";
import Refunds from "../pages/admin/Refunds";

import Customers from "../pages/admin/Customers";
import Staff from "../pages/admin/Staff";
import Roles from "../pages/admin/Roles";

import Coupons from "../pages/admin/Coupons";
import StoreSettings from "../pages/admin/StoreSettings";
import AuditLogs from "../pages/admin/AuditLogs";
import Reports from "../pages/admin/Reports";
import Reconciliation from "../pages/admin/Reconciliation";
import Banners from "../pages/admin/Banners";
import CmsPages from "../pages/admin/CmsPages";
import SupportTickets from "../pages/admin/SupportTickets";

// =====================================================
// 6. COMMON ERROR PAGE
// =====================================================

function MessagePage({ title, message }) {
  return (
    <div className="text-center py-24 px-6">
      <h1 className="text-3xl font-bold">{title}</h1>

      <p className="text-slate-500 mt-3">{message}</p>

      <Link to="/" className="inline-block text-blue-600 mt-6 hover:underline">
        Back to Home
      </Link>
    </div>
  );
}

// =====================================================
// 7. ADMIN UNAUTHORIZED PAGE
// =====================================================

function AdminUnauthorized() {
  return (
    <div className="rounded-xl bg-white p-10 text-center">
      <h1 className="text-5xl font-bold text-red-500">403</h1>

      <h2 className="mt-4 text-xl font-semibold">Access Denied</h2>

      <p className="mt-3 text-slate-500">
        You do not have permission to access this page.
      </p>

      <Link to="/" className="inline-block mt-6 text-blue-600 hover:underline">
        Back to Store
      </Link>
    </div>
  );
}

// =====================================================
// 8. PERMISSION HELPER
// =====================================================

function permit(permission, element) {
  return (
    <PermissionGuard permission={permission} redirect>
      {element}
    </PermissionGuard>
  );
}

// =====================================================
// 9. APPLICATION ROUTES
// =====================================================

export default function AppRoutes() {
  return (
    <Routes>
      {/* ============================================= */}
      {/* CUSTOMER WEBSITE                              */}
      {/* ============================================= */}

      <Route element={<CustomerLayout />}>
        {/* Public Pages */}

        <Route index element={<Home />} />

        <Route path="products" element={<CustomerProducts />} />

        <Route path="products/:id" element={<ProductDetails />} />

        <Route path="about" element={<About />} />

        <Route path="cart" element={<Cart />} />

        {/* =========================================== */}
        {/* AUTHENTICATION ROUTES                       */}
        {/* =========================================== */}

        <Route path="login" element={<Login />} />

        <Route path="register" element={<Register />} />

        <Route path="verify-email" element={<VerifyEmail />} />

        <Route path="forgot-password" element={<ForgotPassword />} />

        <Route path="reset-password" element={<ResetPassword />} />

        <Route path="resend-verification" element={<ResendVerification />} />
        <Route path="pages/:slug" element={<CmsPage />} />

        <Route path="account/notifications" element={<Notifications />} />

        <Route path="account/support" element={<Support />} />

        {/* =========================================== */}
        {/* CUSTOMER PROTECTED ROUTES                   */}
        {/* =========================================== */}

        <Route element={<ProtectedRoute roles={["ROLE_CUSTOMER"]} />}>
          <Route path="wishlist" element={<Wishlist />} />

          <Route path="account/addresses" element={<Addresses />} />

          <Route path="checkout" element={<Checkout />} />

          <Route path="payment/:checkoutId" element={<Payment />} />

          <Route
            path="order-confirmation/:checkoutId"
            element={<OrderConfirmation />}
          />

          {/* Customer Order Management */}

          <Route path="orders" element={<MyOrders />} />

          <Route path="orders/:id" element={<OrderDetails />} />

          <Route path="orders/:id/return/:itemId" element={<ReturnRequest />} />
        </Route>

        {/* =========================================== */}
        {/* AUTHENTICATED ACCOUNT ROUTES                */}
        {/* =========================================== */}

        <Route element={<ProtectedRoute />}>
          <Route path="account" element={<Profile />} />

          <Route path="account/change-password" element={<ChangePassword />} />
        </Route>

        {/* Customer Unauthorized Page */}

        <Route
          path="unauthorized"
          element={
            <MessagePage
              title="403 - Access Denied"
              message="You do not have permission to access this page."
            />
          }
        />
      </Route>

      {/* ============================================= */}
      {/* ADMIN LOGIN                                   */}
      {/* ============================================= */}

      <Route path="/admin/login" element={<Login admin />} />

      {/* ============================================= */}
      {/* ADMIN AND STAFF PROTECTED ROUTES              */}
      {/* ============================================= */}

      <Route
        element={
          <ProtectedRoute
            roles={["ROLE_ADMIN", "ROLE_STAFF"]}
            loginPath="/admin/login"
          />
        }
      >
        <Route path="/admin" element={<AdminLayout />}>
          {/* ========================================= */}
          {/* DASHBOARD                                 */}
          {/* ========================================= */}

          <Route index element={permit("DASHBOARD_READ", <Dashboard />)} />

          {/* ========================================= */}
          {/* PRODUCT MANAGEMENT                        */}
          {/* ========================================= */}

          <Route
            path="products"
            element={permit("PRODUCT_READ", <Products />)}
          />

          <Route
            path="products/new"
            element={permit("PRODUCT_CREATE", <ProductForm />)}
          />

          <Route path="reports" element={permit("REPORT_READ", <Reports />)} />

          <Route
            path="reconciliation"
            element={permit("PAYMENT_RECONCILE", <Reconciliation />)}
          />

          <Route path="banners" element={permit("CMS_READ", <Banners />)} />

          <Route path="cms" element={permit("CMS_READ", <CmsPages />)} />

          <Route
            path="support"
            element={permit("SUPPORT_READ", <SupportTickets />)}
          />

          <Route
            path="products/:id/edit"
            element={permit("PRODUCT_UPDATE", <ProductForm />)}
          />

          {/* ========================================= */}
          {/* CATEGORY AND BRAND MANAGEMENT             */}
          {/* ========================================= */}

          <Route
            path="categories"
            element={permit("PRODUCT_READ", <Categories />)}
          />

          <Route path="brands" element={permit("PRODUCT_READ", <Brands />)} />

          {/* ========================================= */}
          {/* INVENTORY MANAGEMENT                      */}
          {/* ========================================= */}

          <Route
            path="inventory"
            element={permit("INVENTORY_MANAGE", <Inventory />)}
          />

          {/* ========================================= */}
          {/* ORDER MANAGEMENT                          */}
          {/* ========================================= */}

          <Route
            path="orders"
            element={permit("ORDER_READ", <AdminOrders />)}
          />

          <Route
            path="orders/:id"
            element={permit("ORDER_READ", <AdminOrderDetails />)}
          />

          {/* ========================================= */}
          {/* REFUND MANAGEMENT                         */}
          {/* ========================================= */}

          <Route
            path="refunds"
            element={permit("REFUND_MANAGE", <Refunds />)}
          />

          {/* ========================================= */}
          {/* CUSTOMER MANAGEMENT                       */}
          {/* ========================================= */}

          <Route
            path="customers"
            element={permit("CUSTOMER_READ", <Customers />)}
          />

          {/* ========================================= */}
          {/* STAFF AND ROLE MANAGEMENT                 */}
          {/* ========================================= */}

          <Route
            path="staff"
            element={
              <ProtectedRoute roles={["ROLE_ADMIN"]}>
                {permit("STAFF_MANAGE", <Staff />)}
              </ProtectedRoute>
            }
          />

          <Route
            path="roles"
            element={
              <ProtectedRoute roles={["ROLE_ADMIN"]}>
                {permit("ROLE_MANAGE", <Roles />)}
              </ProtectedRoute>
            }
          />

          {/* ========================================= */}
          {/* COUPON MANAGEMENT                         */}
          {/* ========================================= */}

          <Route path="coupons" element={permit("COUPON_READ", <Coupons />)} />

          {/* ========================================= */}
          {/* STORE SETTINGS                            */}
          {/* ========================================= */}

          <Route
            path="settings"
            element={permit("SETTINGS_READ", <StoreSettings />)}
          />

          {/* ========================================= */}
          {/* AUDIT LOGS                                */}
          {/* ========================================= */}

          <Route
            path="audit-logs"
            element={permit("AUDIT_READ", <AuditLogs />)}
          />

          {/* ========================================= */}
          {/* ADMIN UNAUTHORIZED PAGE                   */}
          {/* ========================================= */}

          <Route path="unauthorized" element={<AdminUnauthorized />} />
        </Route>
      </Route>

      {/* ============================================= */}
      {/* 404 - PAGE NOT FOUND                          */}
      {/* ============================================= */}

      <Route
        path="*"
        element={
          <MessagePage
            title="404 - Page Not Found"
            message="The requested page does not exist."
          />
        }
      />
    </Routes>
  );
}
