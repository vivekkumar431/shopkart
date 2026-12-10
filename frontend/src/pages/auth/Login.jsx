import { useState } from "react";
import { useForm } from "react-hook-form";
import { useDispatch } from "react-redux";
import { Link, useNavigate } from "react-router-dom";

import { ShoppingBag, ShieldCheck, Eye, EyeOff } from "lucide-react";

import toast from "react-hot-toast";

import { loginUser } from "../../services/authService";
import { setCredentials } from "../../features/auth/authSlice";

export default function Login({ admin = false }) {
  const dispatch = useDispatch();
  const navigate = useNavigate();

  const [showPassword, setShowPassword] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm();

  const onSubmit = async (values) => {
    try {
      const data = await loginUser(values, admin);

      dispatch(setCredentials(data));

      toast.success("Login successful");

      const isAdmin = data.user.roles.includes("ROLE_ADMIN");

      navigate(isAdmin ? "/admin" : "/account", {
        replace: true,
      });
    } catch (error) {
      toast.error(error.response?.data?.message || "Login failed");
    }
  };

  const inputClass =
    "w-full border border-slate-300 rounded-lg px-4 py-3 " +
    "outline-none focus:ring-2 focus:ring-blue-500";

  return (
    <div
      className={`min-h-[85vh] flex items-center justify-center
      px-4 py-12 ${admin ? "bg-slate-900" : "bg-slate-50"}`}
    >
      <div
        className="w-full max-w-md bg-white
        rounded-2xl border border-slate-200 p-8 shadow-lg"
      >
        <div className="text-center mb-8">
          {admin ? (
            <ShieldCheck size={48} className="mx-auto text-blue-600" />
          ) : (
            <ShoppingBag size={48} className="mx-auto text-blue-600" />
          )}

          <h1 className="text-3xl font-bold mt-4">
            {admin ? "Admin Login" : "Welcome Back"}
          </h1>

          <p className="text-slate-500 mt-2">
            {admin
              ? "Sign in to manage your store"
              : "Login to your ShopKart account"}
          </p>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-5">
          <div>
            <label htmlFor="email" className="font-medium">
              Email Address
            </label>

            <input
              id="email"
              type="email"
              autoComplete="email"
              className={inputClass + " mt-2"}
              placeholder="Enter your email"
              {...register("email", {
                required: "Email is required",
              })}
            />

            <p className="text-sm text-red-500">{errors.email?.message}</p>
          </div>

          <div>
            <label htmlFor="password" className="font-medium">
              Password
            </label>

            <div className="relative mt-2">
              <input
                id="password"
                type={showPassword ? "text" : "password"}
                autoComplete="current-password"
                className={inputClass + " pr-12"}
                placeholder="Enter your password"
                {...register("password", {
                  required: "Password is required",
                })}
              />

              <button
                type="button"
                aria-label="Toggle password visibility"
                className="absolute right-4 top-3.5"
                onClick={() => setShowPassword(!showPassword)}
              >
                {showPassword ? <EyeOff /> : <Eye />}
              </button>
            </div>

            <p className="text-red-500 text-sm">{errors.password?.message}</p>
          </div>
          <div className="flex justify-end">
            <Link
              to="/forgot-password"
              className="text-sm text-blue-600
      hover:underline"
            >
              Forgot Password?
            </Link>
          </div>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full bg-blue-600 hover:bg-blue-700
              text-white rounded-lg py-3 font-semibold
              disabled:opacity-50"
          >
            {isSubmitting ? "Signing in..." : "Login"}
          </button>
        </form>
        {!admin && (
          <Link
            to="/resend-verification"
            className="block text-center
      text-sm text-blue-600 mt-4"
          >
            Haven't verified your email?
          </Link>
        )}
        {!admin && (
          <p className="text-center text-slate-500 mt-6">
            Don't have an account?{" "}
            <Link to="/register" className="text-blue-600 font-semibold">
              Register
            </Link>
          </p>
        )}

        <Link to="/" className="block text-center mt-5 text-slate-500">
          Back to Store
        </Link>
      </div>
    </div>
  );
}
