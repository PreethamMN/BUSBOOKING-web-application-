package com.transitflow.service.notification;

import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.model.Notification;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Optional;

/**
 * Multi-channel notification delivery via HTML email using JavaMailSender and Thymeleaf templates.
 * Falls back cleanly to structured console logging when mail is disabled or in development mode.
 */
@Component
@Order(2)
public class EmailNotificationChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationChannel.class);

    private final Optional<JavaMailSender> mailSender;
    private final TemplateEngine templateEngine;
    private final boolean mailEnabled;
    private final String fromEmail;

    public EmailNotificationChannel(@Autowired(required = false) JavaMailSender mailSender,
                                  TemplateEngine templateEngine,
                                  @Value("${transitflow.mail.enabled:false}") boolean mailEnabled,
                                  @Value("${transitflow.mail.from:noreply@transitflow.com}") String fromEmail) {
        this.mailSender = Optional.ofNullable(mailSender);
        this.templateEngine = templateEngine;
        this.mailEnabled = mailEnabled;
        this.fromEmail = fromEmail;
    }

    @Override
    public boolean supports(NotificationType type) {
        return type != null;
    }

    @Override
    @Async
    public void send(Notification notification) {
        String recipient = notification.getUser().getEmail();
        String subject = "[TransitFlow] " + notification.getTitle();

        if (mailEnabled && mailSender.isPresent()) {
            try {
                MimeMessage mimeMessage = mailSender.get().createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "UTF-8");
                helper.setFrom(fromEmail);
                helper.setTo(recipient);
                helper.setSubject(subject);

                Context context = new Context();
                context.setVariable("userName", notification.getUser().getFullName());
                context.setVariable("title", notification.getTitle());
                context.setVariable("message", notification.getMessage());
                context.setVariable("type", notification.getType().name());

                String html = templateEngine.process("mail/notification", context);
                helper.setText(html, true);

                mailSender.get().send(mimeMessage);
                log.info("Dispatched live email notification to {} (Subject: {})", recipient, subject);
            } catch (Exception e) {
                log.warn("Failed to dispatch live email to {}: {}. Falling back to simulation.", recipient, e.getMessage());
                logSimulatedEmail(recipient, subject, notification.getMessage());
            }
        } else {
            logSimulatedEmail(recipient, subject, notification.getMessage());
        }
    }

    private void logSimulatedEmail(String recipient, String subject, String body) {
        log.info("[SIMULATED EMAIL] To: {} | Subject: {} | Message: {}", recipient, subject, body);
    }
}
