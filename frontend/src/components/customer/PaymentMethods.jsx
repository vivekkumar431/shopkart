import {
  CreditCard,
  Smartphone,
  Landmark,
  Wallet,
  Banknote,
  ShieldCheck,
} from "lucide-react";

export default function PaymentMethods({ method, onChange, disabled }) {
  return (
    <fieldset disabled={disabled} className="space-y-4">
      <h2 className="text-xl font-bold">Select Payment Method</h2>

      <label
        className={`block border rounded-xl p-5
        cursor-pointer ${
          method === "RAZORPAY"
            ? "border-blue-600 bg-blue-50"
            : "border-slate-200"
        }`}
      >
        <div className="flex items-center gap-3">
          <input
            type="radio"
            name="paymentMethod"
            checked={method === "RAZORPAY"}
            onChange={() => onChange("RAZORPAY")}
          />

          <CreditCard className="text-blue-600" />

          <div>
            <h3 className="font-bold">Pay Online</h3>

            <p className="text-sm text-slate-500">
              Secure payment through Razorpay
            </p>
          </div>
        </div>

        <div
          className="grid grid-cols-2
          sm:grid-cols-4 gap-3 mt-5"
        >
          {[
            [Smartphone, "UPI"],
            [CreditCard, "Cards"],
            [Landmark, "Net Banking"],
            [Wallet, "Wallets"],
          ].map(([Icon, label]) => (
            <div
              key={label}
              className="bg-white border rounded-lg
                p-3 flex flex-col items-center gap-2"
            >
              <Icon size={22} />

              <span className="text-xs">{label}</span>
            </div>
          ))}
        </div>
      </label>

      <label
        className={`flex items-center gap-3
        border rounded-xl p-5 cursor-pointer ${
          method === "COD" ? "border-blue-600 bg-blue-50" : "border-slate-200"
        }`}
      >
        <input
          type="radio"
          name="paymentMethod"
          checked={method === "COD"}
          onChange={() => onChange("COD")}
        />

        <Banknote className="text-green-600" />

        <div>
          <h3 className="font-bold">Cash on Delivery</h3>

          <p className="text-sm text-slate-500">Pay when your order arrives</p>
        </div>
      </label>

      <div
        className="flex items-center gap-2
        text-sm text-slate-500"
      >
        <ShieldCheck size={18} />
        Your payment details are handled securely.
      </div>
    </fieldset>
  );
}
