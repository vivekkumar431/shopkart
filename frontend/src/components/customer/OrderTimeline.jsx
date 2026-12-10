import { CheckCircle2, Circle } from "lucide-react";
const steps = [
  "CONFIRMED",
  "PROCESSING",
  "PACKED",
  "SHIPPED",
  "OUT_FOR_DELIVERY",
  "DELIVERED",
];
export default function OrderTimeline({ status, history = [] }) {
  if (status === "CANCELLED") {
    return (
      <div
        className="bg-red-50 text-red-700
p-4 rounded-xl"
      >
        This order has been cancelled.
      </div>
    );
  }
  const current = steps.indexOf(status);
  return (
    <div className="space-y-6">
      {steps.map((step, index) => {
        const completed = index <= current;
        const event = history.find((item) => item.new_status === step);
        return (
          <div key={step} className="flex gap-4">
            {completed ? (
              <CheckCircle2 className="text-green-600 shrink-0" />
            ) : (
              <Circle className="text-slate-300 shrink-0" />
            )}
            <div>
              <h3 className="font-semibold">{step.replaceAll("_", " ")}</h3>
              {event && (
                <p className="text-sm text-slate-500">
                  {new Date(event.created_at).toLocaleString("en-IN")}
                </p>
              )}
            </div>
          </div>
        );
      })}
    </div>
  );
}
