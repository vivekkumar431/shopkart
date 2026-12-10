
import { useEffect } from "react";
import { Bell } from "lucide-react";
import { Link } from "react-router-dom";
import { useDispatch, useSelector } from "react-redux";

import {
  fetchUnreadCount,
  clearNotifications,
} from "../../features/notifications/notificationSlice";

export default function NotificationBell() {
  const dispatch = useDispatch();

  const user = useSelector((state) => state.auth.user);
  const count = useSelector(
    (state) => state.notifications.unreadCount
  );

  const userId = user?.id;

  useEffect(() => {
    dispatch(clearNotifications());

    if (!userId) return;

    const refresh = () => {
      dispatch(fetchUnreadCount());
    };

    refresh();

    const timer = setInterval(refresh, 60000);

    return () => {
      clearInterval(timer);
      dispatch(clearNotifications());
    };
  }, [dispatch, userId]);

  if (!userId) return null;

  return (
    <Link
      to="/account/notifications"
      aria-label={`${count} unread notifications`}
      className="relative inline-flex p-2"
    >
      <Bell size={23} />

      {count > 0 && (
        <span className="absolute right-0 top-0 rounded-full bg-red-600 px-1.5 text-xs text-white">
          {count > 99 ? "99+" : count}
        </span>
      )}
    </Link>
  );
}
