import { useEffect, useState } from "react";
import { useDispatch, useSelector } from "react-redux";
import { Link } from "react-router-dom";
import { loadOrders } from "../../features/order/orderSlice";
import OrderCard from "../../components/customer/OrderCard";
import Loader from "../../components/common/Loader";
export default function MyOrders() {
  const dispatch = useDispatch();
  const [status, setStatus] = useState("");
  const [page, setPage] = useState(0);
  const { items, loading, error, totalPages } = useSelector(
    (state) => state.order,
  );
  useEffect(() => {
    dispatch(
      loadOrders({
        status,
        page,
        size: 10,
      }),
    );
  }, [dispatch, status, page]);
  return (
    <div className="page-container py-10">
      <div
        className="flex flex-wrap
justify-between items-center gap-4 mb-8"
      >
        <h1 className="section-title">My Orders</h1>
        <select
          value={status}
          onChange={(event) => {
            setStatus(event.target.value);
            setPage(0);
          }}
          className="border rounded-lg p-3"
        >
          <option value="">All Orders</option>
          {[
            "CONFIRMED",
            "PROCESSING",
            "PACKED",
            "SHIPPED",
            "OUT_FOR_DELIVERY",
            "DELIVERED",
            "CANCELLED",
          ].map((value) => (
            <option key={value} value={value}>
              {value.replaceAll("_", " ")}
            </option>
          ))}
        </select>
      </div>
      {loading ? (
        <Loader />
      ) : error ? (
        <p className="text-red-600">{error}</p>
      ) : items.length === 0 ? (
        <div className="text-center py-16 space-y-4">
          <h2 className="text-xl font-bold">No orders found</h2>
          <Link to="/products" className="btn-primary">
            Start Shopping
          </Link>
        </div>
      ) : (
        <div className="space-y-5">
          {items.map((order) => (
            <OrderCard key={order.id} order={order} />
          ))}
        </div>
      )}
      <div
        className="flex justify-center
items-center gap-4 mt-8"
      >
        <button
          disabled={page === 0 || loading}
          onClick={() => setPage(page - 1)}
          className="btn-outline disabled:opacity-40"
        >
          Previous
        </button>
        <span>
          Page {totalPages ? page + 1 : 0} of {totalPages}
        </span>
        <button
          disabled={page + 1 >= totalPages || loading}
          onClick={() => setPage(page + 1)}
          className="btn-outline disabled:opacity-40"
        >
          Next
        </button>
      </div>
    </div>
  );
}
