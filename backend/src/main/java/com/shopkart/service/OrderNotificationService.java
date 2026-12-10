package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.annotation.Value;

@Service
public class OrderNotificationService {
    private final CatalogRepository repo;
    private final JavaMailSender mailSender;
    @Value("${app.mail.from}")
    private String from;

    public OrderNotificationService(
            CatalogRepository repo,
            JavaMailSender mailSender) {
        this.repo = repo;
        this.mailSender = mailSender;
    }

    public void queue(
            long orderId,
            String eventKey,
            String subject,
            String message) {
        var user = repo.one("""
                SELECT u.email, o.order_number
                FROM orders o
                JOIN users u ON u.id = o.user_id
                WHERE o.id = ?
                """, orderId);
        repo.update("""
                INSERT INTO order_email_outbox(
                order_id,
                event_key,
                recipient,
                subject,
                message
                )
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                event_key = event_key
                """,
                orderId,
                eventKey,
                user.get("email"),
                subject,
                message + "\n\nOrder: "
                        + user.get("order_number")
                        + "\n\nTeam ShopKart");
    }

    @Scheduled(fixedDelay = 15000)
    public void sendPendingEmails() {
        var rows = repo.list("""
                SELECT * FROM order_email_outbox
                WHERE status = 'PENDING'
                AND attempts < 5
                ORDER BY id LIMIT 20
                """);
        for (var row : rows) {
            long id = ShoppingService.number(row, "id");
            int claimed = repo.update("""
                    UPDATE order_email_outbox
                    SET status = 'SENDING',
                    attempts = attempts + 1
                    WHERE id = ? AND status = 'PENDING'
                    """, id);
            if (claimed != 1) {
                continue;
            }
            try {
                SimpleMailMessage mail = new SimpleMailMessage();
                mail.setFrom(from);
                mail.setTo(
                        row.get("recipient").toString());
                mail.setSubject(row.get("subject").toString());
                mail.setText(
                        row.get("message").toString());
                mailSender.send(mail);
                repo.update("""
                        UPDATE order_email_outbox
                        SET status = 'SENT',
                        sent_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        """, id);
            } catch (Exception error) {
                repo.update("""
                        UPDATE order_email_outbox
                        SET status = CASE
                        WHEN attempts >= 5 THEN 'FAILED'
                        ELSE 'PENDING'
                        END
                        WHERE id = ?
                        """, id);
            }
        }
    }
}