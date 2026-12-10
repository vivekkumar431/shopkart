
import api from "./api";

// =====================================================
// 1. COMMON API METHODS
// =====================================================

const get = async (url, params) =>
    (await api.get(url, { params })).data;

const post = async (url, body) =>
    (await api.post(url, body)).data;

const put = async (url, body) =>
    (await api.put(url, body)).data;

const patch = async (url, body) =>
    (await api.patch(url, body)).data;

const remove = async (url) =>
    (await api.delete(url)).data;


// =====================================================
// 2. ADVANCED SERVICE
// =====================================================

export const advancedService = {

    // =================================================
    // 3. REPORTS AND ANALYTICS
    // =================================================

    summary: (params) =>
        get("/admin/reports/summary", params),

    report: (type, params) =>
        get(`/admin/reports/${type}`, params),


    // =================================================
    // 4. REPORT EXPORT
    // =================================================

    exportReport: async (type, params, format) => {

        const supportedFormats = [
            "csv",
            "xlsx",
            "pdf",
        ];

        const exportFormat = String(format)
            .toLowerCase();

        if (!supportedFormats.includes(exportFormat)) {

            throw new Error(
                "Unsupported report export format"
            );
        }

        const response = await api.get(
            `/admin/reports/${type}/export`,
            {
                params: {
                    ...params,
                    format: exportFormat,
                },

                responseType: "blob",
            }
        );

        const url = URL.createObjectURL(
            response.data
        );

        const link = document.createElement("a");

        try {

            link.href = url;

            link.download =
                `shopkart-${type}.${exportFormat}`;

            document.body.appendChild(link);

            link.click();

        } finally {

            link.remove();

            setTimeout(
                () => URL.revokeObjectURL(url),
                1000
            );
        }
    },


    // =================================================
    // 5. PAYMENT RECONCILIATION
    // =================================================

    reconciliation: () =>
        get("/admin/reconciliation"),

    reconcile: (id) =>
        post(`/admin/reconciliation/${id}`),


    // =================================================
    // 6. ADMIN BANNER MANAGEMENT
    // =================================================

    banners: () =>
        get("/admin/content/banners"),

    saveBanner: (id, body) =>
        id != null

            ? put(
                `/admin/content/banners/${id}`,
                body
            )

            : post(
                "/admin/content/banners",
                body
            ),

    disableBanner: (id) =>
        remove(`/admin/content/banners/${id}`),


    // =================================================
    // 7. PUBLIC BANNERS
    // =================================================

    publicBanners: () =>
        get("/content/banners"),


    // =================================================
    // 8. CMS PAGE MANAGEMENT
    // =================================================

    cmsPages: () =>
        get("/admin/content/pages"),

    savePage: (id, body) =>
        id != null

            ? put(
                `/admin/content/pages/${id}`,
                body
            )

            : post(
                "/admin/content/pages",
                body
            ),

    publicPage: (slug) =>
        get(
            `/content/pages/${encodeURIComponent(slug)}`
        ),


    // =================================================
    // 9. PUBLIC STORE SETTINGS
    // =================================================

    publicSettings: () =>
        get("/content/settings"),


    // =================================================
    // 10. CUSTOMER NOTIFICATIONS
    // =================================================

    notifications: () =>
        get("/notifications"),

    unreadCount: () =>
        get("/notifications/unread-count"),

    readNotification: (id) =>
        patch(`/notifications/${id}/read`),

    readAll: () =>
        patch("/notifications/read-all"),


    // =================================================
    // 11. SUPPORT TICKETS
    // =================================================

    tickets: (admin = false) =>
        get(
            admin
                ? "/admin/support"
                : "/support"
        ),

    ticket: (id, admin = false) => {

        const baseUrl = admin
            ? "/admin/support"
            : "/support";

        return get(`${baseUrl}/${id}`);
    },


    // =================================================
    // 12. CREATE SUPPORT TICKET
    // =================================================

    createTicket: (body) =>
        post("/support", body),


    // =================================================
    // 13. REPLY TO SUPPORT TICKET
    // =================================================

    replyTicket: (
        id,
        message,
        admin = false
    ) => {

        const baseUrl = admin
            ? "/admin/support"
            : "/support";

        return post(
            `${baseUrl}/${id}/reply`,
            { message }
        );
    },


    // =================================================
    // 14. CLOSE SUPPORT TICKET
    // =================================================

    closeTicket: (id) =>
        patch(`/admin/support/${id}/close`),
};
