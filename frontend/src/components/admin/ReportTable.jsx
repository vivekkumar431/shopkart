
export default function ReportTable({ rows = [] }) {

    // =====================================================
    // 1. VALIDATE REPORT DATA
    // =====================================================

    const safeRows = Array.isArray(rows)
        ? rows.filter(
            (row) =>
                row !== null &&
                typeof row === "object" &&
                !Array.isArray(row)
        )
        : [];


    // =====================================================
    // 2. EMPTY REPORT STATE
    // =====================================================

    if (!safeRows.length) {

        return (
            <div className="rounded-lg border border-slate-200 bg-white p-8 text-center">

                <p className="font-medium text-slate-600">
                    No records found.
                </p>

                <p className="mt-1 text-sm text-slate-400">
                    No data is available for the selected report.
                </p>

            </div>
        );
    }


    // =====================================================
    // 3. GENERATE DYNAMIC TABLE HEADERS
    // =====================================================

    const headers = [
        ...new Set(
            safeRows.flatMap(
                (row) => Object.keys(row)
            )
        ),
    ];


    // =====================================================
    // 4. FORMAT COLUMN HEADERS
    // =====================================================

    const formatHeader = (key) => {

        return key
            .replaceAll("_", " ")
            .replace(/([a-z])([A-Z])/g, "$1 $2");
    };


    // =====================================================
    // 5. FORMAT CELL VALUES
    // =====================================================

    const formatValue = (value) => {

        if (
            value === null ||
            value === undefined ||
            value === ""
        ) {
            return "—";
        }

        if (typeof value === "boolean") {
            return value ? "Yes" : "No";
        }

        if (typeof value === "object") {
            return JSON.stringify(value);
        }

        return String(value);
    };


    // =====================================================
    // 6. RENDER REPORT TABLE
    // =====================================================

    return (

        <div className="overflow-hidden rounded-lg border border-slate-200 bg-white">

            <div className="overflow-x-auto">

                <table className="w-full whitespace-nowrap text-left text-sm">

                    {/* TABLE HEADER */}

                    <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">

                        <tr>

                            {headers.map((key) => (

                                <th
                                    key={key}
                                    scope="col"
                                    className="px-4 py-3 font-semibold capitalize"
                                >
                                    {formatHeader(key)}
                                </th>

                            ))}

                        </tr>

                    </thead>


                    {/* TABLE BODY */}

                    <tbody className="divide-y divide-slate-100">

                        {safeRows.map((row, index) => (

                            <tr
                                key={index}
                                className="transition-colors hover:bg-slate-50"
                            >

                                {headers.map((key) => (

                                    <td
                                        key={key}
                                        className="px-4 py-3 text-slate-700"
                                    >
                                        {formatValue(row[key])}
                                    </td>

                                ))}

                            </tr>

                        ))}

                    </tbody>

                </table>

            </div>


            {/* TABLE FOOTER */}

            <div className="border-t border-slate-200 bg-slate-50 px-4 py-3">

                <p className="text-xs text-slate-500">

                    Total records:{" "}

                    <span className="font-semibold text-slate-700">
                        {safeRows.length}
                    </span>

                </p>

            </div>

        </div>
    );
}
