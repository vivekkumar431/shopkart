import { useEffect, useState } from "react";
import { useDispatch, useSelector } from "react-redux";
import { Link } from "react-router-dom";
import { IndianRupee, ShoppingBag, Users, AlertTriangle } from "lucide-react";
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  PieChart,
  Pie,
  Cell,
  Legend,
} from "recharts";
import { fetchDashboard } from "../../features/admin/adminSlice";
import StatCard from "../../components/admin/StatCard";
import {
  PageHeading,
  Panel,
  Status,
  money,
  inputClass,
} from "../../components/admin/AdminUI";
const COLORS = [
  "#2563eb",
  "#16a34a",
  "#f59e0b",
  "#dc2626",
  "#8b5cf6",
  "#64748b",
];
export default function Dashboard() {
  const [days, setDays] = useState(30);
  const dispatch = useDispatch();
  const { dashboard, dashboardStatus, error } = useSelector(
    (state) => state.admin,
  );
  useEffect(() => {
    dispatch(fetchDashboard(days));
  }, [dispatch, days]);
  if (dashboardStatus === "failed") {
    return (
      <div>
        <p className="text-red-600">{error}</p>
        <button
          onClick={() => dispatch(fetchDashboard(days))}
          className="mt-3 text-blue-600"
        >
          Retry
        </button>
      </div>
    );
  }
  if (!dashboard || dashboardStatus === "loading") {
    return <p>Loading dashboard...</p>;
  }
  const summary = dashboard.summary || {};
  return (
    <>
      <PageHeading
        title="Business Overview"
        subtitle="Monitor your store performance"
      >
        <select
          className={`${inputClass} !w-auto`}
          value={days}
          onChange={(e) => setDays(Number(e.target.value))}
        >
          <option value={7}>Last 7 days</option>
          <option value={30}>Last 30 days</option>
          <option value={90}>Last 90 days</option>
          <option value={365}>Last 365 days</option>
        </select>
      </PageHeading>
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          title="Net Delivered Sales"
          value={money(summary.net_delivered_sales)}
          icon={IndianRupee}
          description={`Orders placed in last ${days} days`}
        />
        <StatCard
          title="Total Orders"
          value={summary.total_orders}
          icon={ShoppingBag}
          description={`Last ${days} days`}
        />
        <StatCard
          title="Total Customers"
          value={dashboard.totalCustomers}
          icon={Users}
          description="All registered customers"
        />
        <StatCard
          title="Low Stock"
          value={dashboard.lowStockCount}
          icon={AlertTriangle}
          description="SKUs requiring attention"
        />
      </div>
      <div className="mt-6 grid gap-5 xl:grid-cols-3">
        <div className="min-w-0 xl:col-span-2">
          <Panel title="Sales Performance">
            <ResponsiveContainer width="100%" height={300}>
              <AreaChart data={dashboard.sales}>
                <defs>
                  <linearGradient
                    id="salesGradient"
                    x1="0"
                    y1="0"
                    x2="0"
                    y2="1"
                  >
                    <stop offset="0%" stopColor="#2563eb" stopOpacity={0.35} />
                    <stop
                      offset="100%"
                      stopColor="#2563eb"
                      stopOpacity={0.02}
                    />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="date" fontSize={11} />
                <YAxis fontSize={11} />
                <Tooltip formatter={(value) => money(value)} />
                <Area
                  type="monotone"
                  dataKey="revenue"
                  stroke="#2563eb"
                  strokeWidth={2}
                  fill="url(#salesGradient)"
                />
              </AreaChart>
            </ResponsiveContainer>
          </Panel>
        </div>
        <Panel title="Order Status">
          <ResponsiveContainer width="100%" height={300}>
            <PieChart>
              <Pie
                data={dashboard.orderStatus}
                dataKey="value"
                nameKey="name"
                innerRadius={55}
                outerRadius={85}
                paddingAngle={3}
              >
                {dashboard.orderStatus.map((item, index) => (
                  <Cell key={item.name} fill={COLORS[index % COLORS.length]} />
                ))}
              </Pie>
              <Tooltip />
              <Legend />
            </PieChart>
          </ResponsiveContainer>
        </Panel>
      </div>
      <div className="mt-6">
        <Panel title="Recent Orders">
          <div className="overflow-x-auto">
            <table className="w-full whitespace-nowrap text-left text-sm">
              <thead className="bg-slate-50 text-slate-500">
                <tr>
                  {["Order", "Customer", "Amount", "Status"].map((h) => (
                    <th key={h} className="p-3">
                      {h}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {dashboard.recentOrders.map((order) => (
                  <tr key={order.id} className="border-b border-slate-100">
                    <td className="p-3">
                      <Link
                        to={`/admin/orders/${order.id}`}
                        className="font-medium text-blue-600"
                      >
                        #{order.id}
                      </Link>
                    </td>
                    <td className="p-3">{order.customer}</td>
                    <td className="p-3">{money(order.total_amount)}</td>
                    <td className="p-3">
                      <Status value={order.status} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {!dashboard.recentOrders.length && (
              <p className="p-4 text-slate-500">No orders yet.</p>
            )}
          </div>
        </Panel>
      </div>
      <div className="mt-6">
        <Panel title="Low Stock Alerts">
          {dashboard.lowStock.map((item) => (
            <div
              key={item.variant_id}
              className="flex items-center justify-between gap-3 border-b borderslate-100 py-3"
            >
              <div>
                <p className="font-medium">{item.product_name}</p>
                <p className="text-xs text-slate-500">{item.sku}</p>
              </div>
              <span className="text-sm font-medium text-red-600">
                {item.available_stock} available
              </span>
            </div>
          ))}
          {!dashboard.lowStock.length && (
            <p className="text-sm text-slate-500">No low-stock products.</p>
          )}
          <Link
            to="/admin/inventory"
            className="mt-4 inline-block text-sm font-medium text-blue-600"
          >
            View inventory
          </Link>
        </Panel>
      </div>
    </>
  );
}
