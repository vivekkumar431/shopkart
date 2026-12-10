import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import toast from "react-hot-toast";
import { adminOrderService } from "../../services/orderService";
import { formatPrice, getErrorMessage } from "../../utils/formatters";
import OrderStatusBadge from "../../components/customer/OrderStatusBadge";
const nextStatus = {
  CONFIRMED: "PROCESSING",
  PROCESSING: "PACKED",
  SHIPPED: "OUT_FOR_DELIVERY",
  OUT_FOR_DELIVERY: "DELIVERED",
};
export default function AdminOrderDetails() {
  const { id } = useParams();
  const [data, setData] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [reason, setReason] = useState("");
  const [shipment, setShipment] = useState({
    courierName: "",
    trackingNumber: "",
    trackingUrl: "",
  });
  const load = async () => {
    try {
      setData(await adminOrderService.details(id));
      setError("");
    } catch (error) {
      setError(getErrorMessage(error));
    }
  };
  useEffect(() => {
    load();
  }, [id]);
  const action = async (callback) => {
    setBusy(true);
    try {
      await callback();
      toast.success("Updated successfully");
      await load();
    } catch (error) {
      toast.error(getErrorMessage(error));
    } finally {
      setBusy(false);
    }
  };
  if (error) return <p className="text-red-600">{error}</p>;
  if (!data) return <p>Loading...</p>;
  const { order, items, returns, refunds } = data;
  const next = nextStatus[order.order_status];
  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">Manage Order</h1>
      <div
        className="bg-white border
rounded-xl p-5 space-y-3"
      >
        <p className="font-semibold">{order.order_number}</p>
        <OrderStatusBadge status={order.order_status} />
        <p>Total: {formatPrice(order.total_amount)}</p>
        <p>Payment: {order.payment_method}</p>
        <OrderStatusBadge status={order.payment_status} />
        {next && (
          <button
            disabled={busy}
            className="btn-primary block"
            onClick={() => {
              if (
                next === "DELIVERED" &&
                !window.confirm(
                  "Confirm delivery and COD collection, if applicable?",
                )
              )
                return;
              action(() =>
                adminOrderService.status(id, {
                  status: next,
                  remarks: "Updated by admin",
                }),
              );
            }}
          >
            Mark as {next.replaceAll("_", " ")}
          </button>
        )}
      </div>
      <section
        className="bg-white border
rounded-xl p-5 space-y-3"
      >
        <h2 className="font-bold text-xl">Products</h2>
        {items.map((item) => (
          <div key={item.id} className="flex justify-between border-b py-3">
            <div>
              <p>{item.product_name}</p>
              <p>SKU: {item.sku}</p>
              <p>Qty: {item.quantity}</p>
            </div>
            <strong>{formatPrice(item.line_total)}</strong>
          </div>
        ))}
      </section>
      {order.order_status === "PACKED" && (
        <form
          className="bg-white border rounded-xl p-5 space-y-4"
          onSubmit={(event) => {
            event.preventDefault();
            action(() => adminOrderService.ship(id, shipment));
          }}
        >
          <h2 className="font-bold text-xl">Create Shipment</h2>
          {Object.keys(shipment).map((key) => (
            <input
              key={key}
              value={shipment[key]}
              required={key !== "trackingUrl"}
              placeholder={key}
              onChange={(event) =>
                setShipment((old) => ({
                  ...old,
                  [key]: event.target.value,
                }))
              }
              className="border rounded-lg p-3 w-full"
            />
          ))}
          <button disabled={busy} className="btn-primary">
            Ship Order
          </button>
        </form>
      )}
      {["CONFIRMED", "PROCESSING", "PACKED"].includes(order.order_status) && (
        <div
          className="bg-white border
rounded-xl p-5 space-y-3"
        >
          <h2 className="font-bold">Cancel Order</h2>
          <textarea
            value={reason}
            maxLength={500}
            onChange={(e) => setReason(e.target.value)}
            placeholder="Cancellation reason"
            className="border rounded-lg p-3 w-full"
          />
          <button
            disabled={busy || !reason.trim()}
            onClick={() => {
              if (window.confirm("Cancel order?")) {
                action(() => adminOrderService.cancel(id, reason));
              }
            }}
            className="bg-red-600 text-white
rounded-lg p-3"
          >
            Cancel Order
          </button>
        </div>
      )}
      <section
        className="bg-white border
rounded-xl p-5 space-y-4"
      >
        <h2 className="text-xl font-bold">Return Requests</h2>
        {returns.map((row) => (
          <div key={row.id} className="border rounded-lg p-4">
            <p>Return #{row.id}</p>
            <p>Quantity: {row.quantity}</p>
            <p>Reason: {row.reason}</p>
            <OrderStatusBadge status={row.status} />
            {row.status === "REQUESTED" && (
              <div className="flex gap-3 mt-3">
                {["APPROVED", "REJECTED"].map((status) => (
                  <button
                    key={status}
                    disabled={busy}
                    className="btn-outline"
                    onClick={() =>
                      action(() =>
                        adminOrderService.decideReturn(row.id, {
                          status,
                          remarks: "",
                        }),
                      )
                    }
                  >
                    {status}
                  </button>
                ))}
              </div>
            )}
            {row.status === "APPROVED" && (
              <div className="flex flex-wrap gap-3 mt-3">
                <button
                  disabled={busy}
                  className="btn-primary"
                  onClick={() => {
                    if (window.confirm("Confirm received and sellable?")) {
                      action(() =>
                        adminOrderService.receiveReturn(row.id, true),
                      );
                    }
                  }}
                >
                  Receive & Restock
                </button>
                <button
                  disabled={busy}
                  className="btn-outline"
                  onClick={() => {
                    if (window.confirm("Accept return without restocking?")) {
                      action(() =>
                        adminOrderService.receiveReturn(row.id, false),
                      );
                    }
                  }}
                >
                  Receive Without Restock
                </button>
              </div>
            )}
          </div>
        ))}
      </section>
      <section
        className="bg-white border
rounded-xl p-5 space-y-3"
      >
        <h2 className="font-bold text-xl">Refunds</h2>
        {refunds.map((refund) => (
          <div key={refund.id} className="flex justify-between border-b py-3">
            <span>{formatPrice(refund.amount)}</span>
            <OrderStatusBadge status={refund.status} />
          </div>
        ))}
      </section>
    </div>
  );
}
