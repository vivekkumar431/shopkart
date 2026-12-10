import { useState } from "react";
import { useForm } from "react-hook-form";
import { Link, useNavigate } from "react-router-dom";
import { ShoppingBag, Eye, EyeOff } from "lucide-react";
import toast from "react-hot-toast";

import { registerUser } from "../../services/authService";

export default function Register() {
  const navigate = useNavigate();

  const [showPassword, setShowPassword] = useState(false);

  const {
    register,
    handleSubmit,
    watch,
    formState: { errors, isSubmitting },
  } = useForm();

  const onSubmit = async (data) => {
    try {
      await registerUser({
        fullName: data.fullName,
        email: data.email,
        phone: data.phone || null,
        password: data.password,
      });

      toast.success("Account created. Check your email for verification.");

      navigate("/login", { replace: true });
    } catch (error) {
      toast.error(error.response?.data?.message || "Registration failed");
    }
  };

  const inputClass =
    "w-full border border-slate-300 rounded-lg px-4 py-3 " +
    "outline-none focus:ring-2 focus:ring-blue-500";

  return (
    <div
      className="min-h-[85vh] bg-slate-50
      flex items-center justify-center px-4 py-12"
    >
      <div
        className="w-full max-w-md bg-white
        border border-slate-200 rounded-2xl
        shadow-sm p-8"
      >
        <div className="text-center mb-8">
          <ShoppingBag size={42} className="mx-auto text-blue-600" />

          <h1 className="text-3xl font-bold mt-4">Create Account</h1>

          <p className="text-slate-500 mt-2">Start shopping with ShopKart</p>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-5">
          <div>
            <label htmlFor="fullName" className="font-medium">
              Full Name
            </label>

            <input
              id="fullName"
              className={inputClass + " mt-2"}
              placeholder="Enter full name"
              autoComplete="name"
              {...register("fullName", {
                required: "Full name is required",
                minLength: {
                  value: 2,
                  message: "Minimum 2 characters",
                },
                maxLength: 100,
              })}
            />

            <p className="text-red-500 text-sm">{errors.fullName?.message}</p>
          </div>

          <div>
            <label htmlFor="email" className="font-medium">
              Email Address
            </label>

            <input
              id="email"
              type="email"
              autoComplete="email"
              className={inputClass + " mt-2"}
              placeholder="Enter email"
              {...register("email", {
                required: "Email is required",
                maxLength: 150,
              })}
            />

            <p className="text-red-500 text-sm">{errors.email?.message}</p>
          </div>

          <div>
            <label htmlFor="phone" className="font-medium">
              Phone Number (Optional)
            </label>

            <input
              id="phone"
              type="tel"
              autoComplete="tel"
              className={inputClass + " mt-2"}
              placeholder="Enter phone number"
              {...register("phone", {
                pattern: {
                  value: /^\+?[0-9]{10,15}$/,
                  message: "Invalid phone number",
                },
              })}
            />

            <p className="text-red-500 text-sm">{errors.phone?.message}</p>
          </div>

          <div>
            <label htmlFor="password" className="font-medium">
              Password
            </label>

            <div className="relative mt-2">
              <input
                id="password"
                type={showPassword ? "text" : "password"}
                autoComplete="new-password"
                className={inputClass + " pr-12"}
                placeholder="Create password"
                {...register("password", {
                  required: "Password is required",
                  minLength: {
                    value: 12,
                    message: "Minimum 12 characters",
                  },
                  validate: (value) =>
                    new TextEncoder().encode(value).length <= 72 ||
                    "Maximum 72 UTF-8 bytes",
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

          <div>
            <label htmlFor="confirmPassword" className="font-medium">
              Confirm Password
            </label>

            <input
              id="confirmPassword"
              type="password"
              autoComplete="new-password"
              className={inputClass + " mt-2"}
              placeholder="Confirm password"
              {...register("confirmPassword", {
                required: "Confirm your password",
                validate: (value) =>
                  value === watch("password") || "Passwords do not match",
              })}
            />

            <p className="text-red-500 text-sm">
              {errors.confirmPassword?.message}
            </p>
          </div>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full bg-blue-600 hover:bg-blue-700
              text-white py-3 rounded-lg font-semibold
              disabled:opacity-50"
          >
            {isSubmitting ? "Creating Account..." : "Create Account"}
          </button>
        </form>

        <p className="text-center text-slate-500 mt-6">
          Already have an account?{" "}
          <Link to="/login" className="text-blue-600 font-semibold">
            Login
          </Link>
        </p>
      </div>
    </div>
  );
}
