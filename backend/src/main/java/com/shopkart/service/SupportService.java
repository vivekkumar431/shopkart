
package com.shopkart.service;

import com.shopkart.dto.SupportTicketRequest;
import com.shopkart.repository.CatalogRepository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

@Service
public class SupportService {

    private final JdbcTemplate jdbc;
    private final CatalogRepository repository;
    private final NotificationService notifications;

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public SupportService(
            JdbcTemplate jdbc,
            CatalogRepository repository,
            NotificationService notifications
    ) {
        this.jdbc = jdbc;
        this.repository = repository;
        this.notifications = notifications;
    }

    // =====================================================
    // 2. GET USER ID
    // =====================================================

    private long userId(String email) {

        List<Long> users = jdbc.queryForList("""
                SELECT id
                FROM users
                WHERE email = ?
                  AND enabled = TRUE
                """,
                Long.class,
                email
        );

        if (users.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found or inactive"
            );
        }

        return users.getFirst();
    }

    // =====================================================
    // 3. CREATE SUPPORT TICKET
    // =====================================================

    @Transactional
    public long create(
            String email,
            SupportTicketRequest request
    ) {

        long userId = userId(email);

        // Validate ticket request
        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ticket request is required"
            );
        }

        if (request.subject() == null
                || request.subject().isBlank()
                || request.subject().length() > 200) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subject must contain 1 to 200 characters"
            );
        }

        if (request.category() == null
                || request.category().isBlank()
                || request.category().length() > 50) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Category must contain 1 to 50 characters"
            );
        }

        validateMessage(request.message());

        // Verify order ownership
        if (request.orderId() != null) {

            Long count = jdbc.queryForObject("""
                    SELECT COUNT(*)
                    FROM orders
                    WHERE id = ?
                      AND user_id = ?
                    """,
                    Long.class,
                    request.orderId(),
                    userId
            );

            if (count == null || count == 0) {
                throw notFound();
            }
        }

        // Create support ticket
        long ticketId = repository.insert("""
                INSERT INTO support_tickets (
                    user_id,
                    order_id,
                    subject,
                    category
                )
                VALUES (?, ?, ?, ?)
                """,
                userId,
                request.orderId(),
                request.subject().trim(),
                request.category().trim()
        );

        // Create first ticket message
        jdbc.update("""
                INSERT INTO support_ticket_messages (
                    ticket_id,
                    sender_id,
                    message
                )
                VALUES (?, ?, ?)
                """,
                ticketId,
                userId,
                request.message().trim()
        );

        // Create notification and queue email
        notifications.notifyUser(
                userId,
                "Support ticket created",
                "Your ticket #" + ticketId
                        + " has been received.",
                "SUPPORT",
                true
        );

        return ticketId;
    }

    // =====================================================
    // 4. GET SUPPORT TICKETS
    // =====================================================

    public List<Map<String, Object>> tickets(
            String email,
            boolean admin
    ) {

        long currentUserId = userId(email);

        // Admin: get all support tickets
        if (admin) {

            return jdbc.queryForList("""
                    SELECT
                        t.*,
                        u.full_name AS customer_name
                    FROM support_tickets t
                    JOIN users u
                        ON u.id = t.user_id
                    ORDER BY t.id DESC
                    LIMIT 200
                    """);
        }

        // Customer: get own support tickets
        return jdbc.queryForList("""
                SELECT *
                FROM support_tickets
                WHERE user_id = ?
                ORDER BY id DESC
                LIMIT 100
                """,
                currentUserId
        );
    }

    // =====================================================
    // 5. GET TICKET DETAILS
    // =====================================================

    public Map<String, Object> details(
            long id,
            String email,
            boolean admin
    ) {

        // Find ticket and validate ownership
        Map<String, Object> ticket = findTicket(
                id,
                email,
                admin,
                false
        );

        // Get ticket conversation
        List<Map<String, Object>> messages =
                jdbc.queryForList("""
                        SELECT
                            m.id,
                            m.message,
                            m.created_at,
                            u.full_name AS sender_name
                        FROM support_ticket_messages m
                        JOIN users u
                            ON u.id = m.sender_id
                        WHERE m.ticket_id = ?
                        ORDER BY m.id ASC
                        """,
                        id
                );

        return Map.of(
                "ticket", ticket,
                "messages", messages
        );
    }

    // =====================================================
    // 6. REPLY TO SUPPORT TICKET
    // =====================================================

    @Transactional
    public void reply(
            long id,
            String email,
            String message,
            boolean admin
    ) {

        validateMessage(message);

        // Find and lock support ticket
        Map<String, Object> ticket = findTicket(
                id,
                email,
                admin,
                true
        );

        // Prevent replies to closed tickets
        if ("CLOSED".equals(ticket.get("status"))) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ticket is closed"
            );
        }

        long senderId = userId(email);

        // Save reply
        jdbc.update("""
                INSERT INTO support_ticket_messages (
                    ticket_id,
                    sender_id,
                    message
                )
                VALUES (?, ?, ?)
                """,
                id,
                senderId,
                message.trim()
        );

        // Update ticket status
        jdbc.update("""
                UPDATE support_tickets
                SET
                    status = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                admin ? "IN_PROGRESS" : "OPEN",
                id
        );

        // Notify customer when support team replies
        if (admin) {

            long customerId = ((Number)
                    ticket.get("user_id")).longValue();

            notifications.notifyUser(
                    customerId,
                    "Support ticket updated",
                    "Support team replied to ticket #" + id,
                    "SUPPORT",
                    true
            );
        }
    }

    // =====================================================
    // 7. CLOSE SUPPORT TICKET
    // =====================================================

    @Transactional
    public void close(
            long id,
            String adminEmail
    ) {

        // Find and lock ticket
        Map<String, Object> ticket = findTicket(
                id,
                adminEmail,
                true,
                true
        );

        // Prevent duplicate close notification
        if ("CLOSED".equals(ticket.get("status"))) {
            return;
        }

        // Close ticket
        jdbc.update("""
                UPDATE support_tickets
                SET
                    status = 'CLOSED',
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                id
        );

        long customerId = ((Number)
                ticket.get("user_id")).longValue();

        // Notify customer
        notifications.notifyUser(
                customerId,
                "Support ticket closed",
                "Ticket #" + id + " has been closed.",
                "SUPPORT",
                true
        );
    }

    // =====================================================
    // 8. FIND SUPPORT TICKET
    // =====================================================

    private Map<String, Object> findTicket(
            long id,
            String email,
            boolean admin,
            boolean lock
    ) {

        long currentUserId = userId(email);

        String sql = """
                SELECT *
                FROM support_tickets
                WHERE id = ?
                """;

        // Customers can access only their own tickets
        if (!admin) {
            sql += " AND user_id = ?";
        }

        // Lock record for transactional operations
        if (lock) {
            sql += " FOR UPDATE";
        }

        List<Map<String, Object>> rows;

        if (admin) {

            rows = jdbc.queryForList(
                    sql,
                    id
            );

        } else {

            rows = jdbc.queryForList(
                    sql,
                    id,
                    currentUserId
            );
        }

        if (rows.isEmpty()) {
            throw notFound();
        }

        return rows.getFirst();
    }

    // =====================================================
    // 9. VALIDATE MESSAGE
    // =====================================================

    private void validateMessage(String message) {

        if (message == null || message.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message is required"
            );
        }

        if (message.length() > 5000) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message cannot exceed 5000 characters"
            );
        }
    }

    // =====================================================
    // 10. RESOURCE NOT FOUND
    // =====================================================

    private ResponseStatusException notFound() {

        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Resource not found"
        );
    }
}
