
package com.shopkart.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private final JdbcTemplate jdbc;

    public NotificationService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Create notification and queue email
    @Transactional
    public void notifyUser(
            long userId,
            String title,
            String message,
            String type,
            boolean sendEmail
    ) {
        jdbc.update("""
                INSERT INTO notifications (
                    user_id,
                    title,
                    message,
                    type
                )
                VALUES (?, ?, ?, ?)
                """,
                userId,
                title,
                message,
                type
        );

        if (sendEmail) {
            jdbc.update("""
                    INSERT INTO notification_email_queue (
                        recipient,
                        subject,
                        body
                    )
                    SELECT email, ?, ?
                    FROM users
                    WHERE id = ?
                      AND email_verified = TRUE
                      AND enabled = TRUE
                    """,
                    title,
                    message,
                    userId
            );
        }
    }

    // Get user notifications
    public List<Map<String, Object>> notifications(String email) {
        return jdbc.queryForList("""
                SELECT n.*
                FROM notifications n
                JOIN users u ON u.id = n.user_id
                WHERE u.email = ?
                ORDER BY n.id DESC
                LIMIT 100
                """,
                email
        );
    }

    // Get unread notification count
    public Long unreadCount(String email) {
        return jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM notifications n
                JOIN users u ON u.id = n.user_id
                WHERE u.email = ?
                  AND n.read_at IS NULL
                """,
                Long.class,
                email
        );
    }

    // Mark single notification as read
    public void markRead(long id, String email) {
        jdbc.update("""
                UPDATE notifications n
                JOIN users u ON u.id = n.user_id
                SET n.read_at = CURRENT_TIMESTAMP
                WHERE n.id = ?
                  AND u.email = ?
                  AND n.read_at IS NULL
                """,
                id,
                email
        );
    }

    // Mark all notifications as read
    public void markAllRead(String email) {
        jdbc.update("""
                UPDATE notifications n
                JOIN users u ON u.id = n.user_id
                SET n.read_at = CURRENT_TIMESTAMP
                WHERE u.email = ?
                  AND n.read_at IS NULL
                """,
                email
        );
    }
}
