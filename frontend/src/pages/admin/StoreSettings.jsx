import { useEffect, useState } from "react";
import { useSelector } from "react-redux";
import toast from "react-hot-toast";
import { adminService } from "../../services/adminService";
import {
  Panel,
  PageHeading,
  Field,
  inputClass,
  primaryButton,
  errorMessage,
} from "../../components/admin/AdminUI";
const fields = [
  ["store_name", "Store Name", "text"],
  ["store_email", "Support Email", "email"],
  ["store_phone", "Support Phone", "tel"],
  ["store_address", "Store Address", "text"],
  ["gst_number", "GST Number", "text"],
  ["shipping_charge", "Shipping Charge (₹)", "number"],
  ["free_shipping_minimum", "Free Shipping Above (₹)", "number"],
  ["return_window_days", "Return Window (Days)", "number"],
];
export default function StoreSettings() {
  const [settings, setSettings] = useState({});
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const canManage = useSelector((state) =>
    state.admin.permissions.includes("SETTINGS_MANAGE"),
  );
  useEffect(() => {
    adminService
      .settings()
      .then((rows) => {
        setSettings(
          Object.fromEntries(
            rows.map((row) => [row.setting_key, row.setting_value]),
          ),
        );
      })
      .catch((error) => toast.error(errorMessage(error)))
      .finally(() => setLoading(false));
  }, []);
  async function save(event) {
    event.preventDefault();
    setSaving(true);
    const payload = Object.fromEntries(
      fields.map(([key]) => [key, settings[key] ?? ""]),
    );
    payload.maintenance_mode = settings.maintenance_mode || "false";
    try {
      await adminService.updateSettings(payload);
      toast.success("Store settings saved");
    } catch (error) {
      toast.error(errorMessage(error));
    } finally {
      setSaving(false);
    }
  }
  if (loading) return <p>Loading settings...</p>;
  return (
    <>
      <PageHeading
        title="Store Settings"
        subtitle="Configure your business information"
      />
      <Panel title="General Settings">
        <form onSubmit={save} className="grid gap-5 md:grid-cols-2">
          {fields.map(([key, label, type]) => (
            <Field key={key} label={label}>
              <input
                disabled={!canManage}
                type={type}
                className={inputClass}
                min={type === "number" ? 0 : undefined}
                step={key === "return_window_days" ? "1" : "0.01"}
                value={settings[key] ?? ""}
                onChange={(e) =>
                  setSettings({
                    ...settings,
                    [key]: e.target.value,
                  })
                }
              />
            </Field>
          ))}
          <label className="flex items-center gap-3">
            <input
              disabled={!canManage}
              type="checkbox"
              checked={settings.maintenance_mode === "true"}
              onChange={(e) =>
                setSettings({
                  ...settings,
                  maintenance_mode: String(e.target.checked),
                })
              }
            />
            Maintenance Mode
          </label>
          {canManage && (
            <div className="md:col-span-2">
              <button disabled={saving} className={primaryButton}>
                {saving ? "Saving..." : "Save Settings"}
              </button>
            </div>
          )}
        </form>
      </Panel>
    </>
  );
}
