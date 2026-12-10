
import { useEffect, useState, useCallback } from "react";

import toast from "react-hot-toast";

import { advancedService } from "../../services/advancedService";

import ReportTable from "../../components/admin/ReportTable";

import {
    Panel,
    PageHeading,
    inputClass,
    primaryButton,
    secondaryButton,
} from "../../components/admin/AdminUI";


// =====================================================
// 1. RECONCILIATION COMPONENT
// =====================================================

export default function Reconciliation() {

    const [paymentId, setPaymentId] = useState("");

    const [rows, setRows] = useState([]);

    const [busy, setBusy] = useState(false);

    const [loading, setLoading] = useState(true);

    const [error, setError] = useState("");

    const [result, setResult] = useState(null);


    // =================================================
    // 2. LOAD RECONCILIATION HISTORY
    // =================================================

    const load = useCallback(async () => {

        setLoading(true);

        setError("");

        try {

            const data =
                await advancedService.reconciliation();

            setRows(
                Array.isArray(data)
                    ? data
                    : []
            );

        } catch (error) {

            const message =
                error.response?.data?.message ||
                "Unable to load reconciliation history";

            setError(message);

            toast.error(message);

        } finally {

            setLoading(false);
        }

    }, []);


    // =================================================
    // 3. INITIAL DATA LOADING
    // =================================================

    useEffect(() => {

        load();

    }, [load]);


    // =================================================
    // 4. VERIFY PAYMENT
    // =================================================

    async function reconcile(event) {

        event.preventDefault();

        if (busy) return;

        const id = paymentId.trim();

        if (!/^[1-9]\d*$/.test(id)) {

            toast.error(
                "Enter a valid local payment ID"
            );

            return;
        }

        setBusy(true);

        setResult(null);

        try {

            const response =
                await advancedService.reconcile(id);

            setResult(response);

            if (response.result === "MATCHED") {

                toast.success(
                    "Payment matched successfully"
                );

            } else if (
                response.result === "MISMATCH"
            ) {

                toast.error(
                    response.remarks ||
                    "Payment mismatch detected"
                );

            } else {

                toast.error(
                    response.remarks ||
                    "Unable to verify payment"
                );
            }

            await load();

        } catch (error) {

            toast.error(
                error.response?.data?.message ||
                "Reconciliation failed"
            );

        } finally {

            setBusy(false);
        }
    }


    // =================================================
    // 5. STATUS STYLING
    // =================================================

    const resultClass =
        result?.result === "MATCHED"

            ? "border-green-200 bg-green-50 text-green-700"

            : result?.result === "MISMATCH"

                ? "border-amber-200 bg-amber-50 text-amber-700"

                : "border-red-200 bg-red-50 text-red-700";


    // =================================================
    // 6. RENDER PAGE
    // =================================================

    return (

        <>

            <PageHeading
                title="Payment Reconciliation"
                subtitle="Compare local payments with Razorpay"
            />


            {/* VERIFY PAYMENT PANEL */}

            <Panel title="Verify Payment">

                <p className="mb-4 text-sm text-slate-500">

                    Enter a local payment ID to compare
                    the payment amount and status with
                    Razorpay.

                </p>


                <form
                    onSubmit={reconcile}
                    className="flex flex-wrap items-end gap-3"
                >

                    <div className="w-full max-w-sm">

                        <label
                            htmlFor="payment-id"
                            className="mb-2 block text-sm font-medium text-slate-700"
                        >
                            Local Payment ID
                        </label>

                        <input
                            id="payment-id"
                            type="text"
                            inputMode="numeric"
                            pattern="[1-9][0-9]*"
                            required
                            placeholder="Enter local payment ID"
                            value={paymentId}
                            disabled={busy}
                            onChange={(event) => {

                                setPaymentId(
                                    event.target.value
                                );

                                setResult(null);
                            }}
                            className={`${inputClass} w-full`}
                        />

                    </div>


                    <button
                        type="submit"
                        disabled={
                            busy ||
                            loading ||
                            !paymentId.trim()
                        }
                        className={`${primaryButton} disabled:cursor-not-allowed disabled:opacity-50`}
                    >

                        {busy
                            ? "Checking..."
                            : "Verify Payment"}

                    </button>

                </form>


                {/* RECONCILIATION RESULT */}

                {result && (

                    <div
                        role="status"
                        className={`mt-5 rounded-lg border p-4 ${resultClass}`}
                    >

                        <h3 className="font-semibold">

                            Reconciliation Result:{" "}

                            {result.result || "UNKNOWN"}

                        </h3>

                        <p className="mt-2 text-sm">

                            {result.remarks ||
                                (
                                    result.result === "MATCHED"

                                        ? "Local payment matches Razorpay."

                                        : "Please review the payment details."
                                )}

                        </p>

                    </div>

                )}

            </Panel>


            {/* RECONCILIATION HISTORY */}

            <div className="mt-6">

                <Panel>

                    <div className="mb-5 flex flex-wrap items-center justify-between gap-3">

                        <div>

                            <h2 className="font-semibold text-slate-800">

                                Reconciliation History

                            </h2>

                            <p className="mt-1 text-sm text-slate-500">

                                Review previous payment verification results.

                            </p>

                        </div>


                        <button
                            type="button"
                            onClick={load}
                            disabled={loading || busy}
                            className={`${secondaryButton} disabled:cursor-not-allowed disabled:opacity-50`}
                        >

                            {loading
                                ? "Refreshing..."
                                : "Refresh History"}

                        </button>

                    </div>


                    {/* LOADING STATE */}

                    {loading ? (

                        <div
                            role="status"
                            className="flex flex-col items-center justify-center py-12"
                        >

                            <div className="h-8 w-8 animate-spin rounded-full border-4 border-slate-200 border-t-blue-600" />

                            <p className="mt-3 text-sm text-slate-500">

                                Loading reconciliation history...

                            </p>

                        </div>

                    ) : error ? (

                        /* ERROR STATE */

                        <div
                            role="alert"
                            className="rounded-lg border border-red-200 bg-red-50 p-5 text-center"
                        >

                            <p className="text-sm text-red-700">

                                {error}

                            </p>

                            <button
                                type="button"
                                onClick={load}
                                className="mt-3 text-sm font-semibold text-blue-600 hover:underline"
                            >

                                Try Again

                            </button>

                        </div>

                    ) : (

                        /* HISTORY TABLE */

                        <ReportTable rows={rows} />

                    )}

                </Panel>

            </div>

        </>

    );
}
