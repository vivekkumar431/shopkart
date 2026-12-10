import api from "./api";
export const orderService = {
  list: async (params) => (await api.get("/orders", { params })).data,
  details: async (id) => (await api.get(`/orders/${id}`)).data,
  cancel: async (id, reason) =>
    (await api.post(`/orders/${id}/cancel`, { reason })).data,
  requestReturn: async (id, data) =>
    (await api.post(`/orders/${id}/returns`, data)).data,
  downloadInvoice: async (id) => {
    const response = await api.get(`/orders/${id}/invoice`, {
      responseType: "blob",
    });
    const url = URL.createObjectURL(response.data);
    const link = document.createElement("a");
    link.href = url;
    link.download = `shopkart-${id}.pdf`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  },
};
export const adminOrderService = {
  list: async (params) => (await api.get("/admin/orders", { params })).data,
  details: async (id) => (await api.get(`/admin/orders/${id}`)).data,
  status: async (id, data) =>
    (await api.patch(`/admin/orders/${id}/status`, data)).data,
  cancel: async (id, reason) =>
    (await api.post(`/admin/orders/${id}/cancel`, { reason })).data,
  ship: async (id, data) =>
    (await api.post(`/admin/orders/${id}/shipment`, data)).data,
  returns: async () => (await api.get("/admin/returns")).data,
  decideReturn: async (id, data) =>
    (await api.patch(`/admin/returns/${id}`, data)).data,
  receiveReturn: async (id, restock) =>
    (
      await api.post(`/admin/returns/${id}/receive`, null, {
        params: { restock },
      })
    ).data,
  refunds: async () => (await api.get("/admin/refunds")).data,
  confirmManualRefund: async (id, payoutReference) =>
    (await api.post(`/admin/refunds/${id}/manual-confirm`, { payoutReference }))
      .data,
};
