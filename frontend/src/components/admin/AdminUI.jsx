export const inputClass =
  "w-full rounded-lg border border-slate-300 " +
  "bg-white px-3 py-2.5 text-sm outline-none " +
  "focus:border-blue-500 focus:ring-2 focus:ring-blue-100";
export const primaryButton =
  "rounded-lg bg-blue-600 px-4 py-2.5 text-sm " +
  "font-medium text-white hover:bg-blue-700 " +
  "disabled:opacity-50";
export const secondaryButton =
  "rounded-lg border border-slate-300 bg-white " +
  "px-4 py-2 text-sm hover:bg-slate-50 " +
  "disabled:opacity-50";
export const money = (value) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
  }).format(Number(value || 0));
export const errorMessage = (error) =>
  error.response?.data?.message || error.message || "Something went wrong";
export function Panel({ children, title }) {
  return (
    <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      {title && <h2 className="mb-4 font-semibold text-slate-800">{title}</h2>}
      {children}
    </section>
  );
}
export function PageHeading({ title, subtitle, children }) {
  return (
    <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">{title}</h1>
        <p className="mt-1 text-sm text-slate-500">{subtitle}</p>
      </div>
      {children}
    </div>
  );
}
export function Field({ label, children }) {
  return (
    <label className="block space-y-1.5">
      <span className="text-sm font-medium text-slate-700">{label}</span>
      {children}
    </label>
  );
}
export function Status({ value }) {
  const success = ["ACTIVE", "DELIVERED", "PAID", "ENABLED"].includes(value);
  const danger = ["CANCELLED", "FAILED", "DISABLED"].includes(value);
  return (
    <span
      className={`rounded-full px-2.5 py-1 text-xs font-medium ${
        success
          ? "bg-green-100 text-green-700"
          : danger
            ? "bg-red-100 text-red-700"
            : "bg-slate-100 text-slate-700"
      }`}
    >
      {value}
    </span>
  );
}
export function Pagination({ page, totalPages, setPage }) {
  return (
    <div className="mt-4 flex items-center justify-between">
      <span className="text-sm text-slate-500">
        Page {page + 1} of {Math.max(totalPages, 1)}
      </span>
      <div className="flex gap-2">
        <button
          className={secondaryButton}
          disabled={page === 0}
          onClick={() => setPage(page - 1)}
        >
          Previous
        </button>
        <button
          className={secondaryButton}
          disabled={page + 1 >= totalPages}
          onClick={() => setPage(page + 1)}
        >
          Next
        </button>
      </div>
    </div>
  );
}
