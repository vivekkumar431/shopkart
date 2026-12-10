import { useEffect, useState } from "react";
import { useSelector } from "react-redux";
import toast from "react-hot-toast";
import { adminService } from "../../services/adminService";
import {
  Panel,
  PageHeading,
  Field,
  Status,
  Pagination,
  inputClass,
  primaryButton,
  secondaryButton,
  errorMessage,
} from "../../components/admin/AdminUI";
const emptyForm = {
  fullName: "",
  email: "",
  password: "",
  phone: "",
};
export default function Accounts({ staff = false }) {
  const [data, setData] = useState({
    content: [],
    totalPages: 0,
  });
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [reload, setReload] = useState(0);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState(emptyForm);
  const [selected, setSelected] = useState(null);
  const permissions = useSelector((state) => state.admin.permissions);
  const canManage = permissions.includes(
    staff ? "STAFF_MANAGE" : "CUSTOMER_MANAGE",
  );
  useEffect(() => {
    let active = true;
    setLoading(true);
    const timer = setTimeout(async () => {
      try {
        const method = staff ? adminService.staff : adminService.customers;
        const result = await method({
          search,
          page,
          size: 20,
        });
        if (active) setData(result);
      } catch (error) {
        if (active) toast.error(errorMessage(error));
      } finally {
        if (active) setLoading(false);
      }
    }, 250);
    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [staff, search, page, reload]);
  async function changeStatus(account) {
    if (!window.confirm("Change account status?")) return;
    setBusy(true);
    try {
      const method = staff
        ? adminService.staffStatus
        : adminService.customerStatus;
      await method(account.id, !account.enabled);
      toast.success("Account updated");
      setReload((value) => value + 1);
    } catch (error) {
      toast.error(errorMessage(error));
    } finally {
      setBusy(false);
    }
  }
  async function createStaff(event) {
    event.preventDefault();
    setBusy(true);
    try {
      await adminService.createStaff(form);
      toast.success("Staff account created");
      setForm(emptyForm);
      setShowForm(false);
      setReload((value) => value + 1);
    } catch (error) {
      toast.error(errorMessage(error));
    } finally {
      setBusy(false);
    }
  }
  async function viewCustomer(id) {
    try {
      setSelected(await adminService.customer(id));
    } catch (error) {
      toast.error(errorMessage(error));
    }
  }
  return (
    <>
      <PageHeading
        title={staff ? "Staff Management" : "Customers"}
        subtitle="Manage registered accounts"
      >
        {staff && canManage && (
          <button
            className={primaryButton}
            onClick={() => setShowForm(!showForm)}
          >
            {showForm ? "Close" : "+ Add Staff"}
          </button>
        )}
      </PageHeading>
      {staff && showForm && (
        <div className="mb-5">
          <Panel title="Create Staff Account">
            <form onSubmit={createStaff} className="grid gap-4 md:grid-cols-2">
              {[
                ["fullName", "Full Name", "text"],
                ["email", "Email", "email"],
                ["password", "Password", "password"],
                ["phone", "Phone", "tel"],
              ].map(([key, label, type]) => (
                <Field key={key} label={label}>
                  <input
                    className={inputClass}
                    type={type}
                    required={key !== "phone"}
                    minLength={key === "password" ? 12 : undefined}
                    autoComplete={
                      key === "password" ? "new-password" : undefined
                    }
                    value={form[key]}
                    onChange={(e) =>
                      setForm({
                        ...form,
                        [key]: e.target.value,
                      })
                    }
                  />
                </Field>
              ))}
              <button disabled={busy} className={primaryButton}>
                Create Staff
              </button>
            </form>
          </Panel>
        </div>
      )}
      {selected && (
        <div className="mb-5">
          <Panel title="Customer Details">
            <p>Name: {selected.full_name}</p>
            <p>Email: {selected.email}</p>
            <p>Phone: {selected.phone || "Not provided"}</p>
            <p>Registered: {selected.created_at}</p>
            <button
              className={`${secondaryButton} mt-3`}
              onClick={() => setSelected(null)}
            >
              Close
            </button>
          </Panel>
        </div>
      )}
      <Panel>
        <input
          className={`${inputClass} mb-5 max-w-md`}
          placeholder="Search name or email..."
          value={search}
          onChange={(e) => {
            setSearch(e.target.value);
            setPage(0);
          }}
        />
        {loading ? (
          <p>Loading accounts...</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full whitespace-nowrap text-left text-sm">
              <thead className="bg-slate-50">
                <tr>
                  {["Name", "Email", "Phone", "Status", "Actions"].map((h) => (
                    <th key={h} className="p-3">
                      {h}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {data.content.map((account) => (
                  <tr key={account.id} className="border-b border-slate-100">
                    <td className="p-3 font-medium">{account.full_name}</td>
                    <td className="p-3">{account.email}</td>
                    <td className="p-3">{account.phone || "—"}</td>
                    <td className="p-3">
                      <Status
                        value={account.enabled ? "ENABLED" : "DISABLED"}
                      />
                    </td>
                    <td className="space-x-3 p-3">
                      {!staff && (
                        <button
                          className="text-blue-600"
                          onClick={() => viewCustomer(account.id)}
                        >
                          View
                        </button>
                      )}
                      {canManage && (
                        <button
                          disabled={busy}
                          className={
                            account.enabled ? "text-red-600" : "textgreen-600"
                          }
                          onClick={() => changeStatus(account)}
                        >
                          {account.enabled ? "Disable" : "Enable"}
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {!data.content.length && (
              <p className="p-5 text-center text-slate-500">
                No accounts found.
              </p>
            )}
          </div>
        )}
        <Pagination
          page={page}
          totalPages={data.totalPages}
          setPage={setPage}
        />
      </Panel>
    </>
  );
}
