import { Link } from "react-router-dom";
import { Package } from "lucide-react";
import OrderStatusBadge from "./OrderStatusBadge";
import { formatPrice } from "../../utils/formatters";
export default function OrderCard({ order }) {
  return (
    <article
      className="bg-white border
rounded-xl overflow-hidden"
    >
      <header
        className="bg-slate-50 p-4 flex
flex-wrap justify-between gap-4"
      >
        <div>
          <p className="text-xs text-slate-500">ORDER NUMBER</p>
          <h3 className="font-bold break-all">{order.order_number}</h3>
        </div>
        <OrderStatusBadge status={order.order_status} />
      </header>
      <div
        className="p-5 flex flex-wrap
gap-4 items-center"
      >
        <Package size={42} className="text-blue-600" />
        <div className="flex-1">
          <p>{order.item_count} product lines</p>
          <p className="text-sm text-slate-500">
            {new Date(order.created_at).toLocaleDateString("en-IN")}
          </p>
          <strong>{formatPrice(order.total_amount)}</strong>
        </div>
        <Link to={`/orders/${order.id}`} className="btn-outline">
          View Details
        </Link>
      </div>
    </article>
  );
}
