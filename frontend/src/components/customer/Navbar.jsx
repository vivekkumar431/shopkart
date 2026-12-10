
import { useState } from "react";

import {
  Link,
  NavLink,
  useNavigate,
} from "react-router-dom";

import { useSelector } from "react-redux";
import NotificationBell from "../common/NotificationBell";

import {
  ShoppingBag,
  ShoppingCart,
  Search,
  Heart,
  UserRound,
  Package,
  Menu,
  X,
} from "lucide-react";

export default function Navbar() {
  const navigate = useNavigate();

  const [search, setSearch] = useState("");
  const [mobileMenu, setMobileMenu] = useState(false);

  const categories = useSelector(
    (state) => state.product?.categories ?? []
  );

  const user = useSelector(
    (state) => state.auth?.user
  );

  const cartItems = useSelector(
    (state) => state.cart?.items ?? []
  );

  const wishlistCount = useSelector(
    (state) => state.wishlist?.items?.length ?? 0
  );

  const cartCount = cartItems.reduce(
    (sum, item) => sum + Number(item.quantity ?? 1),
    0
  );

  const mainCategories = categories
    .filter((category) => category.parent_id == null)
    .slice(0, 5);

  // Search products
  const searchProducts = (event) => {
    event.preventDefault();

    const params = new URLSearchParams();

    if (search.trim()) {
      params.set("search", search.trim());
    }

    navigate(`/products?${params.toString()}`);

    setMobileMenu(false);
  };

  // Active navigation style
  const linkClass = ({ isActive }) =>
    `font-medium transition ${
      isActive
        ? "text-blue-600"
        : "text-slate-600 hover:text-blue-600"
    }`;

  const closeMobileMenu = () => {
    setMobileMenu(false);
  };

  return (
    <header className="sticky top-0 z-40 bg-white shadow-sm">

      {/* Top Announcement Bar */}

      <div className="bg-slate-900 text-white text-center text-xs py-2 px-3">
        Welcome to ShopKart — Shop your favorites
      </div>

      <div className="page-container">

        {/* Main Navbar */}

        <div className="flex items-center justify-between gap-4 py-4">

          {/* Mobile Menu Button */}

          <button
            type="button"
            className="lg:hidden"
            aria-label="Toggle navigation"
            aria-expanded={mobileMenu}
            onClick={() =>
              setMobileMenu((previous) => !previous)
            }
          >
            {mobileMenu ? <X /> : <Menu />}
          </button>

          {/* Website Logo */}

          <Link
            to="/"
            onClick={closeMobileMenu}
            className="flex items-center gap-2 text-blue-600 font-bold text-xl sm:text-2xl"
          >
            <ShoppingBag size={30} />
            ShopKart
          </Link>

          {/* Desktop Search */}

          <form
            onSubmit={searchProducts}
            className="hidden md:flex flex-1 max-w-xl items-center border border-slate-300 rounded-lg overflow-hidden"
          >
            <input
              type="search"
              aria-label="Search products"
              placeholder="Search for products..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="flex-1 min-w-0 px-4 py-3 outline-none"
            />

            <button
              type="submit"
              aria-label="Submit search"
              className="bg-blue-600 text-white px-5 self-stretch hover:bg-blue-700"
            >
              <Search size={20} />
            </button>
          </form>

          {/* Account, Wishlist and Cart */}

          <div className="flex items-center gap-4">
             <NotificationBell />

            {/* Account */}

            <Link
              to={user ? "/account" : "/login"}
              className="hidden sm:flex items-center gap-2 hover:text-blue-600"
              aria-label={user ? "My Account" : "Login"}
            >
              <UserRound size={23} />

              <span className="hidden xl:block text-sm">
                {user ? "Account" : "Login"}
              </span>
            </Link>

            {/* Wishlist */}

            <Link
              to="/wishlist"
              aria-label={`Wishlist, ${wishlistCount} products`}
              className="relative hover:text-blue-600"
            >
              <Heart size={23} />

              {wishlistCount > 0 && (
                <span className="absolute -top-2 -right-2 bg-red-500 text-white text-xs rounded-full min-w-5 h-5 px-1 flex items-center justify-center">
                  {wishlistCount}
                </span>
              )}
            </Link>

            {/* Shopping Cart */}

            <Link
              to="/cart"
              aria-label={`Cart, ${cartCount} items`}
              className="relative hover:text-blue-600"
            >
              <ShoppingCart size={25} />

              {cartCount > 0 && (
                <span className="absolute -top-2 -right-2 bg-blue-600 text-white rounded-full min-w-5 h-5 px-1 flex items-center justify-center text-xs">
                  {cartCount}
                </span>
              )}
            </Link>

          </div>
        </div>

        {/* Mobile Search */}

        <form
          onSubmit={searchProducts}
          className="md:hidden flex pb-3 gap-2"
        >
          <input
            type="search"
            aria-label="Search products"
            placeholder="Search products..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="form-input"
          />

          <button
            type="submit"
            aria-label="Submit search"
            className="bg-blue-600 text-white px-4 rounded-lg"
          >
            <Search size={20} />
          </button>
        </form>

        {/* Desktop Navigation */}

        <nav className="hidden lg:flex items-center gap-8 py-3 border-t border-slate-100 text-sm">

          <NavLink
            to="/"
            end
            className={linkClass}
          >
            Home
          </NavLink>

          <NavLink
            to="/products"
            className={linkClass}
          >
            All Products
          </NavLink>

          {/* Product Categories */}

          {mainCategories.map((category) => (
            <Link
              key={category.id}
              to={`/products?categoryId=${category.id}`}
              className="text-slate-600 hover:text-blue-600 font-medium"
            >
              {category.name}
            </Link>
          ))}

          <NavLink
            to="/about"
            className={linkClass}
          >
            About Us
          </NavLink>

          {/* My Orders - Always Visible */}

          <NavLink
            to="/orders"
            className={(props) =>
              `flex items-center gap-2 ${linkClass(props)}`
            }
          >
            <Package size={18} />
            My Orders
          </NavLink>

        </nav>

        {/* Mobile Navigation */}

        {mobileMenu && (
          <nav className="lg:hidden border-t border-slate-200 py-4 flex flex-col gap-4">

            <NavLink
              to="/"
              end
              className={linkClass}
              onClick={closeMobileMenu}
            >
              Home
            </NavLink>

            <NavLink
              to="/products"
              className={linkClass}
              onClick={closeMobileMenu}
            >
              All Products
            </NavLink>

            {/* Mobile Categories */}

            {mainCategories.map((category) => (
              <Link
                key={category.id}
                to={`/products?categoryId=${category.id}`}
                onClick={closeMobileMenu}
              >
                {category.name}
              </Link>
            ))}

            {/* Mobile Account */}

            <Link
              to={user ? "/account" : "/login"}
              onClick={closeMobileMenu}
              className="flex items-center gap-2 hover:text-blue-600"
            >
              <UserRound size={20} />

              {user ? "My Account" : "Login"}
            </Link>

            {/* Mobile My Orders - Always Visible */}

            <NavLink
              to="/orders"
              onClick={closeMobileMenu}
              className={(props) =>
                `flex items-center gap-2 ${linkClass(props)}`
              }
            >
              <Package size={20} />
              My Orders
            </NavLink>

            {/* Mobile Wishlist */}

            <Link
              to="/wishlist"
              onClick={closeMobileMenu}
              className="flex items-center gap-2 hover:text-blue-600"
            >
              <Heart size={20} />
              Wishlist ({wishlistCount})
            </Link>

            {/* Mobile Cart */}

            <Link
              to="/cart"
              onClick={closeMobileMenu}
              className="flex items-center gap-2 hover:text-blue-600"
            >
              <ShoppingCart size={20} />
              Cart ({cartCount})
            </Link>

            <NavLink
              to="/about"
              className={linkClass}
              onClick={closeMobileMenu}
            >
              About Us
            </NavLink>

          </nav>
        )}

      </div>
    </header>
  );
}
