package vn.simmen.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import jakarta.mail.internet.MimeMessage;

@Component
public class MailDispatchTask {

    private static final Logger log = LoggerFactory.getLogger(MailDispatchTask.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${simmen.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${simmen.mail.from:no-reply@simmen.vn}")
    private String fromAddress;

    @Value("${simmen.mail.from-name:SIMMEN Menswear}")
    private String fromName;

    public MailDispatchTask(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    @Async("mailTaskExecutor")
    public void sendHtmlAsync(String toEmail, String subject, String htmlBody) {
        if (!mailEnabled) {
            log.debug("Mail sending disabled (simmen.mail.enabled=false); skipped to={} subject={}", toEmail, subject);
            return;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || toEmail == null || toEmail.isBlank()) {
            return;
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            if (fromName != null && !fromName.isBlank()) {
                helper.setFrom(fromAddress.trim(), fromName.trim());
            } else {
                helper.setFrom(fromAddress.trim());
            }
            helper.setTo(toEmail.trim());
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            sender.send(message);
            log.info("Sent transactional email to={} subject={}", toEmail, subject);
        } catch (Exception ex) {
            log.warn("Failed to send transactional email to={} subject={} reason={}", toEmail, subject, ex.getMessage());
        }
    }
}
