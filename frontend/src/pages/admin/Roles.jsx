import { useEffect, useState } from "react";
import toast from "react-hot-toast";
import { adminService } from "../../services/adminService";
import {
  Panel,
  PageHeading,
  primaryButton,
  errorMessage,
} from "../../components/admin/AdminUI";
export default function Roles() {
  const [permissions, setPermissions] = useState([]);
  const [selected, setSelected] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  useEffect(() => {
    Promise.all([adminService.permissions(), adminService.staffPermissions()])
      .then(([all, assigned]) => {
        setPermissions(all);
        setSelected(assigned);
      })
      .catch((error) => toast.error(errorMessage(error)))
      .finally(() => setLoading(false));
  }, []);
  function toggle(permission) {
    setSelected((previous) =>
      previous.includes(permission)
        ? previous.filter((p) => p !== permission)
        : [...previous, permission],
    );
  }
  async function save() {
    setSaving(true);
    try {
      await adminService.updatePermissions(selected);
      toast.success("Staff permissions updated");
    } catch (error) {
      toast.error(errorMessage(error));
    } finally {
      setSaving(false);
    }
  }
  if (loading) return <p>Loading permissions...</p>;
  return (
    <>
      <PageHeading
        title="Roles & Permissions"
        subtitle="Control staff access to business modules"
      />
      <Panel title="ROLE_STAFF">
        <p className="mb-5 text-sm text-slate-500">
          Administrator access cannot be modified here. Changes apply to all
          staff accounts.
        </p>
        <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
          {permissions
            .filter((p) => !["ROLE_MANAGE", "STAFF_MANAGE"].includes(p))
            .map((permission) => (
              <label
                key={permission}
                className="flex cursor-pointer items-center gap-3 rounded-lg border
border-slate-200 p-4"
              >
                <input
                  type="checkbox"
                  className="h-4 w-4 accent-blue-600"
                  checked={selected.includes(permission)}
                  onChange={() => toggle(permission)}
                />
                <span className="text-sm">
                  {permission.replaceAll("_", " ")}
                </span>
              </label>
            ))}
        </div>
        <button
          disabled={saving || !permissions.length}
          className={`${primaryButton} mt-6`}
          onClick={save}
        >
          {saving ? "Saving..." : "Save Permissions"}
        </button>
      </Panel>
    </>
  );
}
