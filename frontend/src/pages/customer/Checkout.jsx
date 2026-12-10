import { useEffect, useState } from "react";
import toast from "react-hot-toast";

import { shoppingService } from "../../services/shoppingService";
import { getErrorMessage } from "../../utils/formatters";

import AddressForm from "../../components/customer/AddressForm";
import OrderSummary from "../../components/customer/OrderSummary";
import Loader from "../../components/common/Loader";
import { Link, useNavigate } from "react-router-dom";

export default function Checkout() {
  const [addresses, setAddresses] = useState([]);
  const [shippingId, setShippingId] = useState("");
  const [billingId, setBillingId] = useState("");
  const [sameBilling, setSameBilling] = useState(true);

  const [coupon, setCoupon] = useState("");
  const [quote, setQuote] = useState(null);
  const [session, setSession] = useState(null);

  const [showAddress, setShowAddress] = useState(false);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [remaining, setRemaining] = useState(0);
  const navigate = useNavigate();

  useEffect(() => {
    let active = true;

    shoppingService
      .getAddresses()

      .then((data) => {
        if (!active) return;

        setAddresses(data);

        if (data.length) {
          setShippingId(String(data[0].id));
          setBillingId(String(data[0].id));
        }
      })

      .catch((error) => {
        if (active) setError(getErrorMessage(error));
      })

      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (!session) return;

    const tick = () => {
      const seconds = Math.max(
        0,
        Math.ceil((new Date(session.expiresAt).getTime() - Date.now()) / 1000),
      );

      setRemaining(seconds);
    };

    tick();

    const interval = setInterval(tick, 1000);

    return () => clearInterval(interval);
  }, [session]);

  const payload = () => ({
    shippingAddressId: Number(shippingId),

    billingAddressId: Number(sameBilling ? shippingId : billingId),

    couponCode: coupon.trim(),
  });

  const review = async () => {
    if (!shippingId || (!sameBilling && !billingId)) {
      toast.error("Select a valid address");
      return;
    }

    setBusy(true);
    setQuote(null);
    setError("");

    try {
      const result = await shoppingService.checkoutQuote(payload());

      setQuote(result);
    } catch (error) {
      setError(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const reserve = async () => {
    setBusy(true);
    setError("");

    try {
      const result = await shoppingService.reserveCheckout(payload());

      setSession(result);
      setQuote(result.quote);

      toast.success("Inventory reserved");
    } catch (error) {
      setQuote(null);
      setError(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const cancel = async () => {
    setBusy(true);

    try {
      await shoppingService.cancelCheckout(session.checkoutId);

      setSession(null);
      setQuote(null);

      toast.success("Reservation cancelled");
    } catch (error) {
      setError(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const saveAddress = async (data) => {
    try {
      const result = await shoppingService.saveAddress(data);

      setAddresses(result);

      setShippingId(String(result[0].id));
      setBillingId(String(result[0].id));

      setQuote(null);
      setShowAddress(false);
    } catch (error) {
      toast.error(getErrorMessage(error));
    }
  };

  const invalidate = (callback) => {
    callback();
    setQuote(null);
    setError("");
  };

  if (loading) return <Loader />;

  return (
    <div className="page-container py-10">
      <h1 className="section-title mb-8">Checkout</h1>

      {error && (
        <div
          role="alert"
          className="bg-red-50
          text-red-700 rounded-lg p-4 mb-6"
        >
          {error}
        </div>
      )}

      <div
        className="grid lg:grid-cols-[1fr_360px]
        gap-8 items-start"
      >
        <section className="space-y-6">
          <fieldset disabled={busy || Boolean(session)} className="space-y-6">
            <h2 className="text-xl font-bold">Delivery Address</h2>

            {addresses.map((address) => (
              <label
                key={address.id}
                className={`block border rounded-xl p-5 ${
                  shippingId === String(address.id)
                    ? "border-blue-600 bg-blue-50"
                    : "border-slate-200"
                }`}
              >
                <div className="flex items-center gap-3">
                  <input
                    type="radio"
                    name="shippingAddress"
                    checked={shippingId === String(address.id)}
                    onChange={() =>
                      invalidate(() => setShippingId(String(address.id)))
                    }
                  />

                  <strong>{address.full_name}</strong>

                  <span className="text-xs">{address.address_type}</span>
                </div>

                <p className="mt-3 text-slate-600">
                  {address.address_line1}, {address.address_line2},{" "}
                  {address.city}, {address.state} - {address.postal_code}
                </p>

                <p className="mt-2 text-sm">{address.phone}</p>
              </label>
            ))}

            <button
              onClick={() => setShowAddress(!showAddress)}
              className="btn-outline"
            >
              Add New Address
            </button>

            {showAddress && (
              <AddressForm
                onSave={saveAddress}
                onCancel={() => setShowAddress(false)}
              />
            )}

            <h2 className="text-xl font-bold">Billing Address</h2>

            <label className="flex items-center gap-3">
              <input
                type="checkbox"
                checked={sameBilling}
                onChange={(event) =>
                  invalidate(() => setSameBilling(event.target.checked))
                }
              />
              Same as delivery address
            </label>

            {!sameBilling && (
              <select
                value={billingId}
                className="form-input"
                onChange={(event) =>
                  invalidate(() => setBillingId(event.target.value))
                }
              >
                <option value="">Select billing address</option>

                {addresses.map((address) => (
                  <option key={address.id} value={address.id}>
                    {address.full_name} - {address.city}
                  </option>
                ))}
              </select>
            )}

            <h2 className="text-xl font-bold">Coupon Code</h2>

            <div className="flex gap-3">
              <input
                value={coupon}
                placeholder="Enter coupon code"
                className="form-input"
                onChange={(event) =>
                  invalidate(() => setCoupon(event.target.value))
                }
              />

              <button disabled={busy} onClick={review} className="btn-outline">
                Apply
              </button>
            </div>
          </fieldset>

          {session && (
            <div
              className="border border-blue-200
              bg-blue-50 rounded-xl p-5 space-y-3"
            >
              <h2 className="font-bold">
                {remaining > 0 ? "Inventory Reserved" : "Reservation Expired"}
              </h2>

              <p className="text-sm break-all">
                Checkout ID: {session.checkoutId}
              </p>

              <p className="text-2xl font-bold">
                {Math.floor(remaining / 60)}:
                {String(remaining % 60).padStart(2, "0")}
              </p>

              <p className="text-sm text-slate-600">
                Your inventory is reserved temporarily. Complete payment before
                the reservation expires.
              </p>
              <button disabled={busy} onClick={cancel} className="btn-outline">
                {remaining > 0 ? "Cancel Reservation" : "Start Again"}
              </button>
            </div>
          )}
        </section>

        <OrderSummary quote={quote}>
          {!session && (
            <button
              disabled={busy || !shippingId}
              onClick={quote ? reserve : review}
              className="btn-primary w-full"
            >
              {busy
                ? "Please wait..."
                : quote
                  ? "Reserve & Continue"
                  : "Review Order"}
            </button>
          )}

          {session && (
            <button
              disabled={busy || remaining <= 0}
              onClick={() => navigate(`/payment/${session.checkoutId}`)}
              className="btn-primary w-full"
            >
              Continue to Payment
            </button>
          )}

          <Link to="/cart" className="block text-center text-blue-600">
            Back to Cart
          </Link>
        </OrderSummary>
      </div>
    </div>
  );
}
