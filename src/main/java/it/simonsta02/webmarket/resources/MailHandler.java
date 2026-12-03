package it.simonsta02.webmarket.resources;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Sends the workflow notifications by e-mail.
 *
 * Credentials are never hard-coded: they are read from the environment
 * (WEBMARKET_SMTP_USER, WEBMARKET_SMTP_PASSWORD) or from Java system
 * properties with the same names. When they are missing the application
 * keeps working and only the in-application notifications are produced.
 *
 * Messages are delivered asynchronously by a single daemon thread so that
 * a slow or unreachable SMTP server never delays an HTTP request.
 *
 * @author sims
 */
public final class MailHandler {

    private static final Logger LOG = Logger.getLogger(MailHandler.class.getName());
    private static final MailHandler INSTANCE = new MailHandler();

    private final ExecutorService pool = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "webmarket-mail");
        thread.setDaemon(true);
        return thread;
    });

    private final AtomicBoolean configurationWarningLogged = new AtomicBoolean(false);

    private final String host;
    private final String port;
    private final String username;
    private final String password;
    private final String from;
    private final boolean configured;
    private final Properties properties;

    private MailHandler() {
        this.host = setting("WEBMARKET_SMTP_HOST", "smtp.gmail.com");
        this.port = setting("WEBMARKET_SMTP_PORT", "587");
        this.username = setting("WEBMARKET_SMTP_USER", null);
        this.password = setting("WEBMARKET_SMTP_PASSWORD", null);
        this.from = setting("WEBMARKET_SMTP_FROM", username);
        this.configured = username != null && !username.isBlank()
                && password != null && !password.isBlank();
        this.properties = new Properties();
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.host", host);
        properties.put("mail.smtp.port", port);
    }

    public static MailHandler getInstance() {
        return INSTANCE;
    }

    public boolean isConfigured() {
        return configured;
    }

    /**
     * Queues an HTML message. Delivery failures are logged, never thrown.
     */
    public void send(String to, String subject, String htmlBody) {
        if (!configured) {
            if (configurationWarningLogged.compareAndSet(false, true)) {
                LOG.info("SMTP not configured (WEBMARKET_SMTP_USER / WEBMARKET_SMTP_PASSWORD): "
                        + "only in-application notifications will be produced.");
            }
            return;
        }
        if (to == null || to.isBlank()) {
            return;
        }
        pool.submit(() -> deliver(to, subject, htmlBody));
    }

    private void deliver(String to, String subject, String htmlBody) {
        try {
            Session session = Session.getInstance(properties, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(username, password);
                }
            });
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
            message.setSubject(subject, "UTF-8");
            message.setContent(htmlBody, "text/html; charset=utf-8");
            Transport.send(message);
            LOG.log(Level.INFO, "Notification e-mail sent to {0}", to);
        } catch (MessagingException | RuntimeException ex) {
            LOG.log(Level.WARNING, "Unable to send notification e-mail to " + to, ex);
        }
    }

    public void shutdown() {
        pool.shutdownNow();
    }

    private static String setting(String key, String fallback) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            value = System.getProperty(key);
        }
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
