import api from "./api";
const base = "/admin";
const get = async (url, params) => (await api.get(base + url, { params })).data;
const post = async (url, body) => (await api.post(base + url, body)).data;
const put = async (url, body) => (await api.put(base + url, body)).data;
const patch = async (url, body) => (await api.patch(base + url, body)).data;
export const adminService = {
  dashboard: (days = 30) => get("/dashboard", { days }),
  myPermissions: () => get("/me/permissions"),
  customers: (params) => get("/customers", params),
  customer: (id) => get(`/customers/${id}`),
  customerStatus: (id, enabled) =>
    patch(`/customers/${id}/status`, { enabled }),
  staff: (params) => get("/staff", params),
  createStaff: (body) => post("/staff", body),
  staffStatus: (id, enabled) => patch(`/staff/${id}/status`, { enabled }),
  roles: () => get("/roles"),
  permissions: () => get("/permissions"),
  staffPermissions: () => get("/roles/staff/permissions"),
  updatePermissions: (permissions) =>
    put("/roles/staff/permissions", { permissions }),
  coupons: () => get("/coupons"),
  saveCoupon: (id, body) =>
    id ? put(`/coupons/${id}`, body) : post("/coupons", body),
  deactivateCoupon: async (id) =>
    (await api.delete(`${base}/coupons/${id}`)).data,
  settings: () => get("/settings"),
  updateSettings: (body) => put("/settings", body),
  auditLogs: (params) => get("/audit-logs", params),
};
