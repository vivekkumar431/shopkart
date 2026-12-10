import { useCallback, useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import toast from "react-hot-toast";

import { orderService } from "../../services/orderService";

import OrderTimeline from "../../components/customer/OrderTimeline";
import OrderStatusBadge from "../../components/customer/OrderStatusBadge";
import Loader from "../../components/common/Loader";

import { formatPrice, getErrorMessage } from "../../utils/formatters";

export default function OrderDetails() {
  const { id } = useParams();

  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [reason, setReason] = useState("");

  // Load order details
  const load = useCallback(async () => {
    try {
      const response = await orderService.details(id);

      setData(response);
      setError("");
    } catch (error) {
      setError(getErrorMessage(error));
    }
  }, [id]);

  useEffect(() => {
    setData(null);
    setError("");
    setReason("");

    load();
  }, [load]);

  // Cancel order
  const cancel = async () => {
    if (!reason.trim()) {
      toast.error("Enter cancellation reason");
      return;
    }

    if (!window.confirm("Cancel this order?")) {
      return;
    }

    setBusy(true);

    try {
      await orderService.cancel(id, reason.trim());

      toast.success("Order cancelled");

      setReason("");

      await load();
    } catch (error) {
      toast.error(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  // Download invoice
  const download = async () => {
    setBusy(true);

    try {
      await orderService.downloadInvoice(id);
    } catch (error) {
      toast.error(getErrorMessage(error) || "Invoice unavailable");
    } finally {
      setBusy(false);
    }
  };

  // Error state
  if (error) {
    return (
      <div className="page-container py-10 space-y-4">
        <p className="text-red-600">{error}</p>

        <button onClick={load} className="btn-outline">
          Try Again
        </button>

        <Link to="/orders" className="block text-blue-600">
          ← Back to My Orders
        </Link>
      </div>
    );
  }

  // Loading state
  if (!data) {
    return <Loader />;
  }

  const {
    order,
    items = [],
    history = [],
    shipment = [],
    returns = [],
    refunds = [],
  } = data;

  if (!order) {
    return <p className="p-8 text-red-600">Order details not found.</p>;
  }

  // Check cancellation eligibility
  const cancellable = ["CONFIRMED", "PROCESSING", "PACKED"].includes(
    order.order_status,
  );

  // Check invoice availability
  const invoiceAvailable = [
    "SHIPPED",
    "OUT_FOR_DELIVERY",
    "DELIVERED",
  ].includes(order.order_status);

  // Parse shipping address
  let address = order.shipping_address_json;

  if (typeof address === "string") {
    try {
      address = JSON.parse(address);
    } catch {
      address = {};
    }
  }

  const currentShipment = shipment[0];

  return (
    <div className="page-container py-10 space-y-6">
      {/* Back Link */}

      <Link to="/orders" className="text-blue-600 hover:underline">
        ← Back to My Orders
      </Link>

      {/* Order Header */}

      <div className="flex flex-wrap justify-between gap-4">
        <div>
          <h1 className="section-title">Order Details</h1>

          <p className="break-all text-slate-500">{order.order_number}</p>
        </div>

        <OrderStatusBadge status={order.order_status} />
      </div>

      {/* Main Layout */}

      <div className="grid lg:grid-cols-[1fr_340px] gap-6 items-start">
        {/* Left Section */}

        <div className="space-y-6">
          {/* Ordered Products */}

          <section className="border rounded-xl p-5 bg-white space-y-4">
            <h2 className="font-bold text-xl">Ordered Products</h2>

            {items.length === 0 && (
              <p className="text-slate-500">No products found.</p>
            )}

            {items.map((item) => (
              <div key={item.id} className="flex gap-4 border-b pb-4">
                {item.image_url && (
                  <img
                    src={item.image_url}
                    alt={item.product_name}
                    loading="lazy"
                    className="w-20 h-24 object-contain rounded-lg"
                  />
                )}

                <div className="flex-1">
                  <h3 className="font-semibold">{item.product_name}</h3>

                  <p className="text-sm text-slate-500">
                    {item.size} / {item.color}
                  </p>

                  <p>Quantity: {item.quantity}</p>

                  <p className="font-bold">{formatPrice(item.line_total)}</p>

                  {order.order_status === "DELIVERED" &&
                    Number(item.returned_quantity ?? 0) <
                      Number(item.quantity) && (
                      <Link
                        to={`/orders/${id}/return/${item.id}`}
                        className="text-blue-600 text-sm hover:underline"
                      >
                        Request Return
                      </Link>
                    )}
                </div>
              </div>
            ))}
          </section>

          {/* Order Tracking */}

          <section className="border rounded-xl p-5 bg-white space-y-4">
            <h2 className="font-bold text-xl">Track Order</h2>

            <OrderTimeline status={order.order_status} history={history} />

            {currentShipment && (
              <div className="bg-slate-50 p-4 rounded-lg space-y-2">
                <p>Courier: {currentShipment.courier_name}</p>

                <p>AWB: {currentShipment.tracking_number}</p>

                {currentShipment.tracking_url?.startsWith("https://") && (
                  <a
                    href={currentShipment.tracking_url}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="text-blue-600 hover:underline"
                  >
                    Track on Courier Website
                  </a>
                )}
              </div>
            )}
          </section>

          {/* Shipping Address */}

          <section className="border rounded-xl p-5 bg-white space-y-3">
            <h2 className="font-bold text-xl">Shipping Address</h2>

            {Object.entries(address || {})
              .filter(
                ([, value]) =>
                  typeof value === "string" || typeof value === "number",
              )
              .map(([key, value]) => (
                <p key={key}>{String(value)}</p>
              ))}
          </section>

          {/* Return Requests */}

          {returns.length > 0 && (
            <section className="border rounded-xl p-5 bg-white space-y-3">
              <h2 className="font-bold text-xl">Return Requests</h2>

              {returns.map((row) => (
                <div key={row.id} className="border-b pb-3 space-y-2">
                  <p>Return #{row.id}</p>

                  <p>Quantity: {row.quantity}</p>

                  <p>{row.reason}</p>

                  <OrderStatusBadge status={row.status} />
                </div>
              ))}
            </section>
          )}
        </div>

        {/* Right Section - Payment Summary */}

        <aside className="border rounded-xl p-5 bg-white space-y-4">
          <h2 className="text-xl font-bold">Payment Summary</h2>

          {[
            ["Subtotal", order.subtotal],
            ["Discount", -Number(order.discount ?? 0)],
            ["GST included", order.gst_amount],
            ["Shipping", order.shipping_charge],
            ["Total", order.total_amount],
            ["Refunded", order.refunded_amount],
          ].map(([label, value]) => (
            <div key={label} className="flex justify-between gap-2">
              <span>{label}</span>

              <strong>{formatPrice(value ?? 0)}</strong>
            </div>
          ))}

          {/* Payment Status */}

          <OrderStatusBadge status={order.payment_status} />

          {/* Refund Details */}

          {refunds.map((refund) => (
            <div
              key={refund.id}
              className="bg-slate-50 p-3 rounded-lg space-y-2"
            >
              <p>Refund: {formatPrice(refund.amount)}</p>

              <OrderStatusBadge status={refund.status} />
            </div>
          ))}

          {/* Download Invoice */}

          {invoiceAvailable && (
            <button
              type="button"
              disabled={busy}
              onClick={download}
              className="btn-outline w-full disabled:opacity-50"
            >
              Download Invoice
            </button>
          )}

          {/* Cancel Order */}

          {cancellable && (
            <div className="space-y-3">
              <textarea
                value={reason}
                maxLength={500}
                rows={3}
                disabled={busy}
                onChange={(e) => setReason(e.target.value)}
                placeholder="Cancellation reason"
                className="border rounded-lg p-3 w-full resize-none"
              />

              <p className="text-xs text-slate-500 text-right">
                {reason.length}/500
              </p>

              <button
                type="button"
                disabled={busy}
                onClick={cancel}
                className="bg-red-600 hover:bg-red-700 text-white rounded-lg p-3 w-full disabled:opacity-50"
              >
                {busy ? "Please wait..." : "Cancel Order"}
              </button>
            </div>
          )}
        </aside>
      </div>
    </div>
  );
}
