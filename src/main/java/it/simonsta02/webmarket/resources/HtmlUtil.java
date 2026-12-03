package it.simonsta02.webmarket.resources;

/**
 * Minimal HTML escaping helper used for the e-mail bodies (the web pages
 * are escaped by FreeMarker).
 *
 * @author sims
 */
public final class HtmlUtil {

    private HtmlUtil() {
    }

    public static String escape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#39;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }
}
