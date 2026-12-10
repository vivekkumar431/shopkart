
import { useEffect } from "react";
import { useDispatch, useSelector } from "react-redux";
import { Bell } from "lucide-react";
import toast from "react-hot-toast";

import { advancedService } from "../../services/advancedService";
import { fetchNotifications } from "../../features/notifications/notificationSlice";

export default function Notifications() {
  const dispatch = useDispatch();

  const { items = [], status } = useSelector(
    (state) => state.notifications
  );

  // Fetch notifications
  useEffect(() => {
    dispatch(fetchNotifications());
  }, [dispatch]);

  // Mark single notification as read
  async function read(id) {
    try {
      await advancedService.readNotification(id);
      dispatch(fetchNotifications());
    } catch {
      toast.error("Unable to update notification");
    }
  }

  // Mark all notifications as read
  async function readAll() {
    try {
      await advancedService.readAll();
      dispatch(fetchNotifications());
    } catch {
      toast.error("Unable to update notifications");
    }
  }

  return (
    <section className="mx-auto max-w-4xl p-5">

      {/* Notification Header */}
      <div className="mb-6 flex items-center justify-between">
        <h1 className="text-2xl font-bold">
          Notifications
        </h1>

        <button
          type="button"
          className="text-sm text-blue-600"
          onClick={readAll}
        >
          Mark all as read
        </button>
      </div>

      {/* Loading State */}
      {status === "loading" && (
        <p>Loading...</p>
      )}

      {/* Error State */}
      {status === "failed" && (
        <p>Unable to load notifications.</p>
      )}

      {/* Notification List */}
      {items.map((item) => (
        <button
          type="button"
          key={item.id}
          onClick={() => read(item.id)}
          className={`mb-3 flex w-full gap-4 rounded-xl border p-4 text-left ${
            item.read_at ? "bg-white" : "bg-blue-50"
          }`}
        >
          <Bell
            size={22}
            className="shrink-0 text-blue-600"
          />

          <div>
            <h3 className="font-semibold">
              {item.title}
            </h3>

            <p className="mt-1 text-sm text-slate-600">
              {item.message}
            </p>

            <p className="mt-2 text-xs text-slate-400">
              {item.created_at}
            </p>
          </div>
        </button>
      ))}

      {/* Empty State */}
      {status === "succeeded" && !items.length && (
        <p className="py-12 text-center text-slate-500">
          No notifications yet.
        </p>
      )}
    </section>
  );
}
