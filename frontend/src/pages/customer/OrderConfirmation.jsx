import { useEffect, useState } from "react";

import { useParams, Link } from "react-router-dom";

import { CheckCircle2, Package, Clock } from "lucide-react";

import { paymentService } from "../../services/paymentService";

import { formatPrice, getErrorMessage } from "../../utils/formatters";

import Loader from "../../components/common/Loader";

export default function OrderConfirmation() {
  const { checkoutId } = useParams();

  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = async () => {
    setLoading(true);
    setError("");

    try {
      setResult(await paymentService.getStatus(checkoutId));
    } catch (error) {
      setError(getErrorMessage(error));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [checkoutId]);

  if (loading) return <Loader />;

  if (error || result?.status !== "CONFIRMED") {
    return (
      <div
        className="page-container py-16 text-center
        space-y-5"
      >
        <Clock size={60} className="mx-auto text-amber-500" />

        <h1 className="text-2xl font-bold">Order Confirmation Pending</h1>

        <p>{error || "We are waiting for payment confirmation."}</p>

        <button onClick={load} className="btn-primary">
          Refresh Status
        </button>
      </div>
    );
  }

  const order = result.order;

  return (
    <div className="page-container py-12">
      <div
        className="max-w-xl mx-auto border
        rounded-2xl bg-white p-8 text-center space-y-6"
      >
        <CheckCircle2 size={80} className="mx-auto text-green-600" />

        <h1 className="text-3xl font-bold">Order Confirmed!</h1>

        <p className="text-slate-500">Thank you for shopping with ShopKart.</p>

        <div
          className="bg-slate-50 rounded-xl
          p-5 space-y-4 text-left"
        >
          <div>
            <p className="text-sm text-slate-500">Order Number</p>

            <p className="font-bold break-all">{order.order_number}</p>
          </div>

          <div className="flex justify-between">
            <span>Total Amount</span>

            <strong>{formatPrice(order.total_amount)}</strong>
          </div>

          <div className="flex justify-between">
            <span>Payment Method</span>

            <span>{order.payment_method}</span>
          </div>

          <div className="flex justify-between">
            <span>Payment Status</span>

            <span
              className={
                order.payment_status === "PAID"
                  ? "text-green-600"
                  : "text-amber-600"
              }
            >
              {order.payment_status}
            </span>
          </div>

          <div className="flex justify-between">
            <span>Order Status</span>

            <span className="text-green-600">{order.order_status}</span>
          </div>
        </div>

        <div
          className="flex justify-center
          items-center gap-2 text-slate-600"
        >
          <Package size={20} />
          Your order has been received.
        </div>
        <Link to={`/orders/${order.id}`} className="btn-outline block">
          View Order Details
        </Link>
        <Link to="/orders" className="text-blue-600 block">
          View My Orders
        </Link>

        <Link to="/products" className="btn-primary block">
          Continue Shopping
        </Link>
      </div>
    </div>
  );
}
