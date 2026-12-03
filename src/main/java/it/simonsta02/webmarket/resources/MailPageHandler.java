package it.simonsta02.webmarket.resources;

/**
 * Builds the HTML page used as body of the notification e-mails.
 *
 * @author sims
 */
public final class MailPageHandler {

    private MailPageHandler() {
    }

    public static String createPage(String heading, String message, String linkUrl, String linkLabel) {
        StringBuilder html = new StringBuilder(512);
        html.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\"></head>")
                .append("<body style=\"font-family:system-ui,-apple-system,'Segoe UI',sans-serif;")
                .append("color:#20242c;line-height:1.5\">")
                .append("<div style=\"max-width:560px;margin:0 auto;padding:24px\">")
                .append("<h1 style=\"font-size:20px;margin:0 0 16px\">WebMarket</h1>")
                .append("<h2 style=\"font-size:17px;margin:0 0 12px\">")
                .append(HtmlUtil.escape(heading)).append("</h2>")
                .append("<p style=\"margin:0 0 20px\">").append(HtmlUtil.escape(message)).append("</p>");
        if (linkUrl != null && !linkUrl.isBlank()) {
            html.append("<p style=\"margin:0 0 24px\"><a href=\"").append(HtmlUtil.escape(linkUrl))
                    .append("\" style=\"background:#2156a5;color:#ffffff;text-decoration:none;")
                    .append("padding:10px 18px;border-radius:6px;display:inline-block\">")
                    .append(HtmlUtil.escape(linkLabel == null ? "Open WebMarket" : linkLabel))
                    .append("</a></p>");
        }
        html.append("<hr style=\"border:none;border-top:1px solid #dde1e7;margin:24px 0\">")
                .append("<p style=\"font-size:12px;color:#5b6472;margin:0\">")
                .append("This message was generated automatically by WebMarket. Do not reply.</p>")
                .append("</div></body></html>");
        return html.toString();
    }

    /**
     * Absolute link to the detail page of a request.
     */
    public static String requestLink(Integer requestId) {
        if (requestId == null) {
            return baseUrl() + "/Login";
        }
        return baseUrl() + "/Request?id=" + requestId;
    }

    public static String baseUrl() {
        String value = System.getenv("WEBMARKET_BASE_URL");
        if (value == null || value.isBlank()) {
            value = System.getProperty("WEBMARKET_BASE_URL");
        }
        if (value == null || value.isBlank()) {
            value = "http://localhost:8080/WebMarket";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
