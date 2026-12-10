import { Link } from "react-router-dom";

import { ShoppingBag, ShoppingCart, UserRound } from "lucide-react";

export default function Footer() {
  return (
    <footer
      className="bg-slate-900 text-slate-300
      mt-16"
    >
      <div className="page-container py-12">
        <div
          className="grid grid-cols-1
          sm:grid-cols-2 lg:grid-cols-4 gap-10"
        >
          <div>
            <Link
              to="/"
              className="flex items-center gap-2
                text-white text-2xl font-bold mb-4"
            >
              <ShoppingBag />
              ShopKart
            </Link>

            <p className="text-sm leading-7">
              Discover products for your everyday needs. Explore our latest
              collections and find your favorites.
            </p>
          </div>

          <div>
            <h3 className="text-white font-semibold mb-5">Quick Links</h3>

            <div className="flex flex-col gap-3 text-sm">
              <Link to="/">Home</Link>
              <Link to="/products">All Products</Link>
              <Link to="/about">About Us</Link>
              <Link to="/pages/about-us">About Us</Link>
              <Link to="/pages/privacy-policy">Privacy Policy</Link>
              <Link to="/pages/terms-and-conditions">Terms & Conditions</Link>
              <Link to="/pages/return-policy">Return Policy</Link>
            </div>
          </div>

          <div>
            <h3 className="text-white font-semibold mb-5">My Account</h3>

            <div className="flex flex-col gap-3 text-sm">
              <Link to="/account">My Profile</Link>
              <Link to="/wishlist">Wishlist</Link>
              <Link to="/cart">Shopping Cart</Link>
            </div>
          </div>

          <div>
            <h3 className="text-white font-semibold mb-5">Customer Support</h3>

            <div className="space-y-4 text-sm">
              <Link to="/account" className="flex items-center gap-2">
                <UserRound size={18} />
                Manage your account
              </Link>

              <Link to="/cart" className="flex items-center gap-2">
                <ShoppingCart size={18} />
                Shopping assistance
              </Link>
            </div>
          </div>
        </div>

        <div
          className="border-t border-slate-700
          mt-10 pt-6 text-center text-sm"
        >
          © {new Date().getFullYear()} ShopKart. All rights reserved.
        </div>
      </div>
    </footer>
  );
}
