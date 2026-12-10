import { useEffect, useState } from "react";
import { useSelector } from "react-redux";
import toast from "react-hot-toast";
import { adminService } from "../../services/adminService";
import {
  Panel,
  PageHeading,
  Field,
  Status,
  inputClass,
  primaryButton,
  secondaryButton,
  money,
  errorMessage,
} from "../../components/admin/AdminUI";
const empty = {
  code: "",
  discountType: "PERCENTAGE",
  discountValue: "",
  minimumOrderAmount: "0",
  maximumDiscount: "",
  usageLimit: "100",
  startsAt: "",
  expiresAt: "",
  active: true,
};
export default function Coupons() {
  const [coupons, setCoupons] = useState([]);
  const [form, setForm] = useState(empty);
  const [editing, setEditing] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const [saving, setSaving] = useState(false);
  const canManage = useSelector((state) =>
    state.admin.permissions.includes("COUPON_MANAGE"),
  );
  async function load() {
    try {
      setCoupons(await adminService.coupons());
    } catch (error) {
      toast.error(errorMessage(error));
    }
  }
  useEffect(() => {
    load();
  }, []);
  function edit(coupon) {
    setEditing(coupon.id);
    setShowForm(true);
    setForm({
      code: coupon.code,
      discountType: coupon.discount_type,
      discountValue: coupon.discount_value,
      minimumOrderAmount: coupon.minimum_order_amount,
      maximumDiscount: coupon.maximum_discount ?? "",
      usageLimit: coupon.usage_limit,
      startsAt: String(coupon.starts_at).replace(" ", "T").slice(0, 16),
      expiresAt: String(coupon.expires_at).replace(" ", "T").slice(0, 16),
      active: Boolean(coupon.active),
    });
  }
  async function save(event) {
    event.preventDefault();
    setSaving(true);
    try {
      await adminService.saveCoupon(editing, {
        ...form,
        code: form.code.toUpperCase(),
        discountValue: Number(form.discountValue),
        minimumOrderAmount: Number(form.minimumOrderAmount),
        maximumDiscount:
          form.maximumDiscount === "" ? null : Number(form.maximumDiscount),
        usageLimit: Number(form.usageLimit),
      });
      toast.success("Coupon saved");
      setForm(empty);
      setEditing(null);
      setShowForm(false);
      await load();
    } catch (error) {
      toast.error(errorMessage(error));
    } finally {
      setSaving(false);
    }
  }
  async function deactivate(id) {
    if (!window.confirm("Deactivate this coupon?")) return;
    try {
      await adminService.deactivateCoupon(id);
      toast.success("Coupon deactivated");
      await load();
    } catch (error) {
      toast.error(errorMessage(error));
    }
  }
  return (
    <>
      <PageHeading
        title="Coupon Management"
        subtitle="Create and manage promotional discounts"
      >
        {canManage && (
          <button
            className={primaryButton}
            onClick={() => {
              setForm(empty);
              setEditing(null);
              setShowForm(true);
            }}
          >
            + Create Coupon
          </button>
        )}
      </PageHeading>
      {showForm && canManage && (
        <div className="mb-6">
          <Panel title={editing ? "Edit Coupon" : "New Coupon"}>
            <form onSubmit={save} className="grid gap-4 md:grid-cols-2">
              <Field label="Coupon Code">
                <input
                  required
                  className={inputClass}
                  value={form.code}
                  onChange={(e) =>
                    setForm({ ...form, code: e.target.value.toUpperCase() })
                  }
                />
              </Field>
              <Field label="Discount Type">
                <select
                  className={inputClass}
                  value={form.discountType}
                  onChange={(e) =>
                    setForm({ ...form, discountType: e.target.value })
                  }
                >
                  <option value="PERCENTAGE">Percentage</option>
                  <option value="FIXED">Fixed Amount</option>
                </select>
              </Field>
              {[
                ["discountValue", "Discount Value", "0.01", "0.01"],
                ["minimumOrderAmount", "Minimum Order", "0.01", "0"],
                ["maximumDiscount", "Maximum Discount", "0.01", "0.01"],
                ["usageLimit", "Usage Limit", "1", "1"],
              ].map(([key, label, step, min]) => (
                <Field key={key} label={label}>
                  <input
                    type="number"
                    className={inputClass}
                    step={step}
                    min={min}
                    required={key !== "maximumDiscount"}
                    value={form[key]}
                    onChange={(e) =>
                      setForm({ ...form, [key]: e.target.value })
                    }
                  />
                </Field>
              ))}
              {[
                ["startsAt", "Start Date"],
                ["expiresAt", "Expiry Date"],
              ].map(([key, label]) => (
                <Field key={key} label={label}>
                  <input
                    required
                    type="datetime-local"
                    className={inputClass}
                    value={form[key]}
                    onChange={(e) =>
                      setForm({ ...form, [key]: e.target.value })
                    }
                  />
                </Field>
              ))}
              <label className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={form.active}
                  onChange={(e) =>
                    setForm({ ...form, active: e.target.checked })
                  }
                />
                Active Coupon
              </label>
              <div className="flex gap-3">
                <button className={primaryButton} disabled={saving}>
                  Save Coupon
                </button>
                <button
                  type="button"
                  className={secondaryButton}
                  onClick={() => setShowForm(false)}
                >
                  Cancel
                </button>
              </div>
            </form>
          </Panel>
        </div>
      )}
      <Panel>
        <div className="overflow-x-auto">
          <table className="w-full whitespace-nowrap text-left text-sm">
            <thead className="bg-slate-50">
              <tr>
                {[
                  "Code",
                  "Discount",
                  "Minimum Order",
                  "Usage",
                  "Status",
                  "Actions",
                ].map((h) => (
                  <th key={h} className="p-3">
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {coupons.map((coupon) => (
                <tr key={coupon.id} className="border-b border-slate-100">
                  <td className="p-3 font-bold">{coupon.code}</td>
                  <td className="p-3">
                    {coupon.discount_type === "PERCENTAGE"
                      ? `${coupon.discount_value}%`
                      : money(coupon.discount_value)}
                  </td>
                  <td className="p-3">{money(coupon.minimum_order_amount)}</td>
                  <td className="p-3">
                    {coupon.used_count} / {coupon.usage_limit}
                  </td>
                  <td className="p-3">
                    <Status value={coupon.active ? "ACTIVE" : "DISABLED"} />
                  </td>
                  <td className="space-x-3 p-3">
                    {canManage && (
                      <>
                        <button
                          className="text-blue-600"
                          onClick={() => edit(coupon)}
                        >
                          Edit
                        </button>
                        <button
                          className="text-red-600"
                          onClick={() => deactivate(coupon.id)}
                        >
                          Disable
                        </button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Panel>
    </>
  );
}
