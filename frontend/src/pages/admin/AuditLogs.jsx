
import { useEffect, useState } from "react";

import toast from "react-hot-toast";

import {
  RefreshCw,
  ClipboardList,
  AlertCircle,
} from "lucide-react";

import { adminService } from "../../services/adminService";

import {
  Panel,
  PageHeading,
  Pagination,
  errorMessage,
} from "../../components/admin/AdminUI";

export default function AuditLogs() {

  // =====================================================
  // 1. STATE MANAGEMENT
  // =====================================================

  const [page, setPage] = useState(0);

  const [data, setData] = useState({
    content: [],
    totalPages: 0,
    totalElements: 0,
  });

  const [loading, setLoading] = useState(true);

  const [error, setError] = useState("");

  const [refreshKey, setRefreshKey] = useState(0);

  const pageSize = 20;


  // =====================================================
  // 2. FETCH AUDIT LOGS
  // =====================================================

  useEffect(() => {

    let active = true;

    setLoading(true);
    setError("");

    adminService
      .auditLogs({
        page,
        size: pageSize,
      })

      .then((result) => {

        if (!active) return;

        setData({
          content: result?.content ?? [],
          totalPages: result?.totalPages ?? 0,
          totalElements: result?.totalElements ?? 0,
        });

      })

      .catch((err) => {

        if (!active) return;

        const message = errorMessage(err);

        setError(message);

        toast.error(message);

      })

      .finally(() => {

        if (active) {
          setLoading(false);
        }

      });

    return () => {
      active = false;
    };

  }, [page, refreshKey]);


  // =====================================================
  // 3. REFRESH AUDIT LOGS
  // =====================================================

  const refreshLogs = () => {

    setRefreshKey((previous) => previous + 1);

  };


  // =====================================================
  // 4. TABLE HEADINGS
  // =====================================================

  const tableHeaders = [
    "ID",
    "Actor",
    "Action",
    "Resource",
    "Description",
    "IP Address",
    "Date",
  ];


  // =====================================================
  // 5. USER INTERFACE
  // =====================================================

  return (
    <>

      {/* Page Heading */}

      <PageHeading
        title="Admin Audit Logs"
        subtitle="Monitor administrative activity and security events"
      />


      {/* Audit Summary */}

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 mb-6">

        <div className="bg-white border border-slate-200 rounded-xl p-5">

          <div className="flex items-center justify-between">

            <div>

              <p className="text-sm text-slate-500">
                Total Audit Logs
              </p>

              <h2 className="text-3xl font-bold text-slate-900 mt-2">
                {data.totalElements}
              </h2>

            </div>

            <div className="bg-blue-50 text-blue-600 p-3 rounded-xl">

              <ClipboardList size={26} />

            </div>

          </div>

        </div>


        <div className="bg-white border border-slate-200 rounded-xl p-5">

          <div className="flex items-center justify-between">

            <div>

              <p className="text-sm text-slate-500">
                Current Page Records
              </p>

              <h2 className="text-3xl font-bold text-slate-900 mt-2">
                {data.content.length}
              </h2>

            </div>

            <div className="bg-slate-100 text-slate-600 p-3 rounded-xl">

              <ClipboardList size={26} />

            </div>

          </div>

        </div>

      </div>


      {/* Audit Logs Panel */}

      <Panel>

        {/* Table Toolbar */}

        <div className="flex flex-wrap items-center justify-between gap-3 mb-5">

          <div>

            <h2 className="text-lg font-semibold text-slate-900">
              Activity History
            </h2>

            <p className="text-sm text-slate-500">
              Administrative actions recorded by the system
            </p>

          </div>

          <button
            type="button"
            onClick={refreshLogs}
            disabled={loading}
            className="flex items-center gap-2 px-4 py-2 border border-slate-300 rounded-lg text-sm font-medium hover:bg-slate-50 disabled:opacity-50 disabled:cursor-not-allowed"
          >

            <RefreshCw
              size={17}
              className={loading ? "animate-spin" : ""}
            />

            Refresh

          </button>

        </div>


        {/* Loading State */}

        {loading ? (

          <div className="flex flex-col items-center justify-center py-16">

            <div className="w-9 h-9 border-4 border-blue-100 border-t-blue-600 rounded-full animate-spin" />

            <p className="text-slate-500 mt-4">
              Loading audit activity...
            </p>

          </div>

        ) : error ? (

          /* Error State */

          <div className="flex flex-col items-center justify-center py-16">

            <AlertCircle
              size={40}
              className="text-red-500"
            />

            <p className="text-red-600 mt-3 text-center">
              {error}
            </p>

            <button
              type="button"
              onClick={refreshLogs}
              className="mt-4 px-5 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700"
            >
              Try Again
            </button>

          </div>

        ) : (

          /* Audit Logs Table */

          <div className="overflow-x-auto">

            <table className="w-full text-left text-sm">

              {/* Table Header */}

              <thead className="bg-slate-50 text-slate-600">

                <tr>

                  {tableHeaders.map((heading) => (

                    <th
                      key={heading}
                      scope="col"
                      className="p-3 whitespace-nowrap font-semibold"
                    >
                      {heading}
                    </th>

                  ))}

                </tr>

              </thead>


              {/* Table Body */}

              <tbody>

                {data.content.map((log) => (

                  <tr
                    key={log.id}
                    className="border-b border-slate-100 hover:bg-slate-50 transition"
                  >

                    {/* ID */}

                    <td className="p-3 text-slate-500">
                      #{log.id}
                    </td>


                    {/* Actor */}

                    <td className="p-3 font-medium text-slate-900">
                      {log.actor_email || "—"}
                    </td>


                    {/* Action */}

                    <td className="p-3 whitespace-nowrap">

                      <span className="inline-flex px-2.5 py-1 rounded-md bg-slate-100 text-slate-700 text-xs font-semibold">

                        {log.action || "—"}

                      </span>

                    </td>


                    {/* Resource */}

                    <td className="p-3">

                      <p className="font-medium text-slate-700">
                        {log.resource_type || "—"}
                      </p>

                      {log.resource_id && (

                        <p className="text-xs text-slate-500 mt-1">
                          ID: {log.resource_id}
                        </p>

                      )}

                    </td>


                    {/* Description */}

                    <td className="p-3 min-w-[240px] break-words text-slate-600">

                      {log.description || "—"}

                    </td>


                    {/* IP Address */}

                    <td className="p-3 whitespace-nowrap font-mono text-xs text-slate-600">

                      {log.ip_address || "—"}

                    </td>


                    {/* Created Date */}

                    <td className="p-3 whitespace-nowrap text-slate-500">

                      {log.created_at || "—"}

                    </td>

                  </tr>

                ))}

              </tbody>

            </table>


            {/* Empty State */}

            {data.content.length === 0 && (

              <div className="flex flex-col items-center justify-center py-16">

                <ClipboardList
                  size={48}
                  className="text-slate-300"
                />

                <h3 className="font-semibold text-slate-700 mt-4">
                  No Audit Activity Found
                </h3>

                <p className="text-sm text-slate-500 mt-2">
                  Administrative activity will appear here.
                </p>

              </div>

            )}

          </div>

        )}


        {/* Pagination */}

        {!loading && !error && data.totalPages > 1 && (

          <div className="mt-5">

            <Pagination
              page={page}
              totalPages={data.totalPages}
              setPage={setPage}
            />

          </div>

        )}

      </Panel>

    </>
  );
}
