package it.simonsta02.webmarket.resources;

import it.simonsta02.webmarket.resources.entity.Users;
import java.util.List;

/**
 * Shortcut for the workflow e-mails: builds the HTML page and the link to
 * the request, then delegates to the asynchronous {@link MailHandler}.
 *
 * @author sims
 */
public final class Mails {

    private Mails() {
    }

    public static void send(Users recipient, String subject, String heading,
            String message, Integer requestId) {
        if (recipient == null || recipient.getEmail() == null) {
            return;
        }
        String body = MailPageHandler.createPage(heading, message,
                MailPageHandler.requestLink(requestId), "Open the request");
        MailHandler.getInstance().send(recipient.getEmail(), "[WebMarket] " + subject, body);
    }

    public static void sendAll(List<Users> recipients, String subject, String heading,
            String message, Integer requestId) {
        if (recipients == null) {
            return;
        }
        for (Users recipient : recipients) {
            send(recipient, subject, heading, message, requestId);
        }
    }
}
