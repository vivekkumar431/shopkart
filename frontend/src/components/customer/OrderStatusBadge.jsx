const colors = {
  CONFIRMED: "bg-blue-100 text-blue-700",
  PROCESSING: "bg-indigo-100 text-indigo-700",
  PACKED: "bg-purple-100 text-purple-700",
  SHIPPED: "bg-cyan-100 text-cyan-700",
  OUT_FOR_DELIVERY: "bg-amber-100 text-amber-700",
  DELIVERED: "bg-green-100 text-green-700",
  CANCELLED: "bg-red-100 text-red-700",
  PAID: "bg-green-100 text-green-700",
  REFUNDED: "bg-green-100 text-green-700",
  FAILED: "bg-red-100 text-red-700",
};
export default function OrderStatusBadge({ status }) {
  return (
    <span
      className={`inline-flex px-3 py-1
rounded-full text-xs font-semibold
${colors[status] || "bg-slate-100 text-slate-700"}`}
    >
      {String(status || "").replaceAll("_", " ")}
    </span>
  );
}
