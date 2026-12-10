
import { useEffect, useState, useCallback } from "react";

import {
    ResponsiveContainer,
    BarChart,
    Bar,
    XAxis,
    YAxis,
    Tooltip,
    CartesianGrid,
    Legend,
} from "recharts";

import { useSelector } from "react-redux";
import toast from "react-hot-toast";

import { advancedService } from "../../services/advancedService";

import ReportTable from "../../components/admin/ReportTable";

import {
    Panel,
    PageHeading,
    inputClass,
    primaryButton,
    secondaryButton,
    money,
} from "../../components/admin/AdminUI";


// =====================================================
// 1. DATE FORMATTER
// =====================================================

const dateString = (date) => {

    const parts = new Intl.DateTimeFormat("en-CA", {
        timeZone: "Asia/Kolkata",
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
    }).formatToParts(date);

    const year = parts.find(
        (part) => part.type === "year"
    ).value;

    const month = parts.find(
        (part) => part.type === "month"
    ).value;

    const day = parts.find(
        (part) => part.type === "day"
    ).value;

    return `${year}-${month}-${day}`;
};


// =====================================================
// 2. DEFAULT REPORT FILTERS
// =====================================================

const defaultFilters = () => ({
    from: dateString(
        new Date(Date.now() - 29 * 86400000)
    ),
    to: dateString(new Date()),
    type: "sales",
});


// =====================================================
// 3. NUMERIC VALUE HELPER
// =====================================================

const toNumber = (value) => {

    const number = Number(value ?? 0);

    return Number.isFinite(number)
        ? number
        : 0;
};


// =====================================================
// 4. REPORTS COMPONENT
// =====================================================

export default function Reports() {

    const [filters, setFilters] = useState(
        defaultFilters
    );

    const { from, to, type } = filters;

    const [appliedFilters, setAppliedFilters] =
        useState(filters);

    const [summary, setSummary] = useState({});

    const [rows, setRows] = useState([]);

    const [loading, setLoading] = useState(true);

    const [exporting, setExporting] =
        useState(false);

    const [loaded, setLoaded] = useState(null);

    const [error, setError] = useState("");

    const permissions = useSelector(
        (state) => state.admin?.permissions
    );

    const safePermissions = Array.isArray(permissions)
        ? permissions
        : [];

    const canReadGst = safePermissions.includes(
        "GST_REPORT_READ"
    );

    const canExport = safePermissions.includes(
        "REPORT_EXPORT"
    );


    // =================================================
    // 5. UPDATE FILTER
    // =================================================

    const updateFilter = (key, value) => {

        setFilters((previous) => ({
            ...previous,
            [key]: value,
        }));
    };


    // =================================================
    // 6. VALIDATE FILTERS
    // =================================================

    function generateReport() {

        if (!from || !to || from > to) {

            toast.error("Select valid dates");

            return;
        }

        const days =
            (
                new Date(to).getTime() -
                new Date(from).getTime()
            ) / 86400000;

        if (!Number.isFinite(days) || days > 365) {

            toast.error(
                "Date range cannot exceed 365 days"
            );

            return;
        }

        if (type === "gst" && !canReadGst) {

            toast.error(
                "You do not have permission to view GST reports"
            );

            return;
        }

        setLoading(true);

        setLoaded(null);

        setAppliedFilters({
            from,
            to,
            type,
        });
    }


    // =================================================
    // 7. LOAD REPORT DATA
    // =================================================

    const load = useCallback(async (reportFilters) => {

        const params = {
            from: reportFilters.from,
            to: reportFilters.to,
        };

        const [totals, report] = await Promise.all([

            advancedService.summary(params),

            advancedService.report(
                reportFilters.type,
                params
            ),

        ]);

        return {
            totals,
            report,
        };

    }, []);


    // =================================================
    // 8. LOAD INITIAL AND GENERATED REPORTS
    // =================================================

    useEffect(() => {

        let active = true;

        async function fetchReports() {

            setLoading(true);

            setLoaded(null);

            setError("");

            setSummary({});

            setRows([]);

            try {

                const { totals, report } =
                    await load(appliedFilters);

                if (!active) return;

                setSummary(totals ?? {});

                setRows(
                    Array.isArray(report)
                        ? report
                        : []
                );

                setLoaded({
                    ...appliedFilters,
                });

            } catch (error) {

                if (!active) return;

                const message =
                    error.response?.data?.message ||
                    "Unable to load reports";

                setSummary({});

                setRows([]);

                setError(message);

                toast.error(message);

            } finally {

                if (active) {

                    setLoading(false);
                }
            }
        }

        fetchReports();

        return () => {

            active = false;
        };

    }, [appliedFilters, load]);


    // =================================================
    // 9. CHECK FILTER CHANGES
    // =================================================

    const changed =
        !loaded ||
        loaded.type !== type ||
        loaded.from !== from ||
        loaded.to !== to;


    // =================================================
    // 10. EXPORT REPORT
    // =================================================

    async function download(format) {

        if (
            !loaded ||
            loading ||
            exporting ||
            changed ||
            !canExport ||
            (loaded.type === "gst" && !canReadGst)
        ) {
            return;
        }

        setExporting(true);

        try {

            await advancedService.exportReport(
                loaded.type,
                {
                    from: loaded.from,
                    to: loaded.to,
                },
                format
            );

            toast.success(
                `${format.toUpperCase()} report downloaded`
            );

        } catch {

            toast.error("Report export failed");

        } finally {

            setExporting(false);
        }
    }


    // =================================================
    // 11. PREPARE CHART DATA
    // =================================================

    const chartData = rows.map((row) => ({
        ...row,

        gross_sales: toNumber(row.gross_sales),

        net_sales: toNumber(row.net_sales),

        refunds: toNumber(row.refunds),
    }));


    // =================================================
    // 12. SUMMARY CARDS
    // =================================================

    const summaryCards = [

        [
            "Gross Sales",
            money(toNumber(summary.gross_sales)),
        ],

        [
            "Net Sales",
            money(toNumber(summary.net_sales)),
        ],

        [
            "Refunds",
            money(toNumber(summary.refunds)),
        ],

        [
            "Total Orders",
            toNumber(summary.total_orders),
        ],
    ];


    // =================================================
    // 13. RENDER REPORT PAGE
    // =================================================

    return (

        <>

            <PageHeading
                title="Reports & Analytics"
                subtitle="Analyze store performance"
            />


            {/* REPORT FILTERS */}

            <Panel>

                <div className="grid items-end gap-4 md:grid-cols-4">

                    <div>

                        <label
                            htmlFor="report-from"
                            className="mb-2 block text-sm font-medium text-slate-700"
                        >
                            From Date
                        </label>

                        <input
                            id="report-from"
                            type="date"
                            className={inputClass}
                            value={from}
                            max={to || undefined}
                            onChange={(e) =>
                                updateFilter(
                                    "from",
                                    e.target.value
                                )
                            }
                        />

                    </div>


                    <div>

                        <label
                            htmlFor="report-to"
                            className="mb-2 block text-sm font-medium text-slate-700"
                        >
                            To Date
                        </label>

                        <input
                            id="report-to"
                            type="date"
                            className={inputClass}
                            value={to}
                            min={from || undefined}
                            onChange={(e) =>
                                updateFilter(
                                    "to",
                                    e.target.value
                                )
                            }
                        />

                    </div>


                    <div>

                        <label
                            htmlFor="report-type"
                            className="mb-2 block text-sm font-medium text-slate-700"
                        >
                            Report Type
                        </label>

                        <select
                            id="report-type"
                            className={inputClass}
                            value={type}
                            onChange={(e) =>
                                updateFilter(
                                    "type",
                                    e.target.value
                                )
                            }
                        >

                            <option value="sales">
                                Sales Report
                            </option>

                            <option value="products">
                                Product Report
                            </option>

                            <option value="customers">
                                Customer Report
                            </option>

                            <option value="order-status">
                                Order Status
                            </option>

                            {canReadGst && (

                                <option value="gst">
                                    GST Report
                                </option>

                            )}

                        </select>

                    </div>


                    <button
                        type="button"
                        disabled={loading || exporting}
                        onClick={generateReport}
                        className={`${primaryButton} disabled:cursor-not-allowed disabled:opacity-50`}
                    >

                        {loading
                            ? "Generating..."
                            : "Generate Report"}

                    </button>

                </div>

            </Panel>


            {/* ERROR MESSAGE */}

            {error && (

                <div
                    role="alert"
                    className="mt-4 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700"
                >
                    {error}
                </div>

            )}


            {/* FILTER CHANGE MESSAGE */}

            {loaded && changed && (

                <div className="mt-4 rounded-lg border border-amber-200 bg-amber-50 p-4 text-sm text-amber-700">

                    Filters have changed. Generate a new
                    report to view or export updated data.

                </div>

            )}


            {/* SUMMARY CARDS */}

            <div className="my-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">

                {summaryCards.map(([label, value]) => (

                    <Panel key={label}>

                        <p className="text-sm text-slate-500">
                            {label}
                        </p>

                        <h2 className="mt-2 text-2xl font-bold text-slate-800">

                            {loading || !loaded
                                ? "—"
                                : value}

                        </h2>

                    </Panel>

                ))}

            </div>


            {/* REVENUE PERFORMANCE CHART */}

            {!loading &&
                loaded?.type === "sales" &&
                chartData.length > 0 && (

                    <div className="mb-6">

                        <Panel title="Revenue Performance">

                            <ResponsiveContainer
                                width="100%"
                                height={320}
                            >

                                <BarChart data={chartData}>

                                    <CartesianGrid
                                        strokeDasharray="3 3"
                                        vertical={false}
                                    />

                                    <XAxis
                                        dataKey="date"
                                        fontSize={11}
                                    />

                                    <YAxis
                                        fontSize={11}
                                        tickFormatter={(value) =>
                                            Number(value).toLocaleString(
                                                "en-IN"
                                            )
                                        }
                                    />

                                    <Tooltip
                                        formatter={(value) =>
                                            money(toNumber(value))
                                        }
                                    />

                                    <Legend />

                                    <Bar
                                        dataKey="gross_sales"
                                        name="Gross Sales"
                                        fill="#2563eb"
                                        radius={[4, 4, 0, 0]}
                                    />

                                    <Bar
                                        dataKey="net_sales"
                                        name="Net Sales"
                                        fill="#16a34a"
                                        radius={[4, 4, 0, 0]}
                                    />

                                    <Bar
                                        dataKey="refunds"
                                        name="Refunds"
                                        fill="#f59e0b"
                                        radius={[4, 4, 0, 0]}
                                    />

                                </BarChart>

                            </ResponsiveContainer>

                        </Panel>

                    </div>

                )}


            {/* REPORT DETAILS */}

            <Panel>

                <div className="mb-5 flex flex-wrap items-center justify-between gap-3">

                    <div>

                        <h2 className="font-semibold text-slate-800">
                            Report Details
                        </h2>

                        {loaded && (

                            <p className="mt-1 text-xs text-slate-500">

                                {loaded.from} to {loaded.to}

                            </p>

                        )}

                    </div>


                    {/* EXPORT BUTTONS */}

                    {canExport &&
                        (loaded?.type !== "gst" || canReadGst) && (

                            <div className="flex flex-wrap gap-2">

                                {["csv", "xlsx", "pdf"].map(
                                    (format) => (

                                        <button
                                            key={format}
                                            type="button"
                                            disabled={
                                                exporting ||
                                                loading ||
                                                changed
                                            }
                                            className={`${secondaryButton} disabled:cursor-not-allowed disabled:opacity-50`}
                                            onClick={() =>
                                                download(format)
                                            }
                                        >

                                            {exporting
                                                ? "Exporting..."
                                                : format.toUpperCase()}

                                        </button>

                                    )
                                )}

                            </div>

                        )}

                </div>


                {/* REPORT TABLE */}

                {loading ? (

                    <div
                        role="status"
                        className="flex flex-col items-center justify-center py-12"
                    >

                        <div className="h-8 w-8 animate-spin rounded-full border-4 border-slate-200 border-t-blue-600" />

                        <p className="mt-3 text-sm text-slate-500">
                            Generating report...
                        </p>

                    </div>

                ) : error ? (

                    <div className="py-8 text-center text-sm text-slate-500">

                        Unable to display report.

                        <button
                            type="button"
                            onClick={generateReport}
                            className="ml-2 font-medium text-blue-600 hover:underline"
                        >
                            Retry
                        </button>

                    </div>

                ) : (

                    <ReportTable rows={rows} />

                )}

            </Panel>

        </>

    );
}
