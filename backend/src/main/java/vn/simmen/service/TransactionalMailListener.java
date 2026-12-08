package vn.simmen.service;

import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class TransactionalMailListener {

    private static final Logger log = LoggerFactory.getLogger(TransactionalMailListener.class);

    public record TransactionalEmailEvent(String toEmail, String subject, String htmlBody, Supplier<String> htmlRenderer) {
        public TransactionalEmailEvent(String toEmail, String subject, String htmlBody) {
            this(toEmail, subject, htmlBody, null);
        }

        public String resolveHtmlBody() {
            if (htmlBody != null) {
                return htmlBody;
            }
            return htmlRenderer != null ? htmlRenderer.get() : "";
        }
    }

    private final MailDispatchTask mailDispatchTask;

    public TransactionalMailListener(MailDispatchTask mailDispatchTask) {
        this.mailDispatchTask = mailDispatchTask;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onTransactionalEmail(TransactionalEmailEvent event) {
        if (event == null) {
            return;
        }
        try {
            String html = event.resolveHtmlBody();
            mailDispatchTask.sendHtmlAsync(event.toEmail(), event.subject(), html);
        } catch (Exception ex) {
            log.error("Failed to render or schedule transactional email to={} subject={}: {}",
                    event.toEmail(), event.subject(), ex.getMessage(), ex);
        }
    }
}
