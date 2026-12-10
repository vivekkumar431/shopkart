
package com.shopkart.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class NotificationEmailWorker {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationEmailWorker.class);

    private final JdbcTemplate jdbc;
    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    // Constructor injection
    public NotificationEmailWorker(
            JdbcTemplate jdbc,
            JavaMailSender mailSender
    ) {
        this.jdbc = jdbc;
        this.mailSender = mailSender;
    }

    // =====================================================
    // 1. SEND PENDING EMAILS
    // =====================================================

    @Scheduled(fixedDelay = 30000)
    public void sendPendingEmails() {

        List<Map<String, Object>> emails = jdbc.queryForList("""
                SELECT
                    id,
                    recipient,
                    subject,
                    body,
                    attempts
                FROM notification_email_queue
                WHERE status = 'PENDING'
                  AND next_attempt_at <= CURRENT_TIMESTAMP
                  AND attempts < 5
                ORDER BY id
                LIMIT 20
                """);

        for (Map<String, Object> email : emails) {

            long id = ((Number) email.get("id")).longValue();

            // Claim email before processing
            int claimed = jdbc.update("""
                    UPDATE notification_email_queue
                    SET
                        status = 'PROCESSING',
                        attempts = attempts + 1,
                        next_attempt_at = DATE_ADD(
                            CURRENT_TIMESTAMP,
                            INTERVAL 10 MINUTE
                        )
                    WHERE id = ?
                      AND status = 'PENDING'
                      AND attempts < 5
                      AND next_attempt_at <= CURRENT_TIMESTAMP
                    """,
                    id
            );

            if (claimed != 1) {
                continue;
            }

            try {

                // Prepare email message
                SimpleMailMessage message =
                        new SimpleMailMessage();

                message.setFrom(from);

                message.setTo(
                        email.get("recipient").toString()
                );

                message.setSubject(
                        email.get("subject").toString()
                );

                message.setText(
                        email.get("body").toString()
                );

                // Send email
                mailSender.send(message);

                // Mark email as sent
                jdbc.update("""
                        UPDATE notification_email_queue
                        SET status = 'SENT'
                        WHERE id = ?
                          AND status = 'PROCESSING'
                        """,
                        id
                );

                log.info(
                        "Notification email sent. Queue ID: {}",
                        id
                );

            } catch (Exception exception) {

                log.warn(
                        "Notification email processing failed. Queue ID: {}, Error: {}",
                        id,
                        exception.getClass().getSimpleName()
                );

                // Retry failed email
                jdbc.update("""
                        UPDATE notification_email_queue
                        SET
                            status = CASE
                                WHEN attempts >= 5 THEN 'FAILED'
                                ELSE 'PENDING'
                            END,
                            next_attempt_at = DATE_ADD(
                                CURRENT_TIMESTAMP,
                                INTERVAL 5 MINUTE
                            )
                        WHERE id = ?
                          AND status = 'PROCESSING'
                        """,
                        id
                );
            }
        }
    }

    // =====================================================
    // 2. RECOVER STUCK EMAILS
    // =====================================================

    @Scheduled(fixedDelay = 60000)
    public void recoverStuckEmails() {

        int recovered = jdbc.update("""
                UPDATE notification_email_queue
                SET status = CASE
                    WHEN attempts >= 5 THEN 'FAILED'
                    ELSE 'PENDING'
                END
                WHERE status = 'PROCESSING'
                  AND next_attempt_at < CURRENT_TIMESTAMP
                """);

        if (recovered > 0) {

            log.warn(
                    "Recovered stuck notification emails: {}",
                    recovered
            );
        }
    }
}
