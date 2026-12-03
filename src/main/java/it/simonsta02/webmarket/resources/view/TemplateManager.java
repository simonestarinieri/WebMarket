package it.simonsta02.webmarket.resources.view;

import freemarker.core.HTMLOutputFormat;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateExceptionHandler;
import freemarker.template.TemplateModelException;
import jakarta.servlet.ServletContext;
import java.io.IOException;
import java.io.StringWriter;
import java.util.Map;

/**
 * Shared FreeMarker configuration. The configuration is created once when
 * the application starts and is thread safe.
 *
 * HTML auto-escaping is enabled by the HTML output format, so every
 * <code>${...}</code> interpolation is escaped unless explicitly marked
 * otherwise (never done in this project).
 *
 * @author sims
 */
public final class TemplateManager {

    private static final TemplateManager INSTANCE = new TemplateManager();

    private volatile Configuration configuration;

    private TemplateManager() {
    }

    public static TemplateManager getInstance() {
        return INSTANCE;
    }

    public synchronized void init(ServletContext context) {
        if (configuration != null) {
            return;
        }
        Configuration cfg = new Configuration(Configuration.VERSION_2_3_34);
        cfg.setTemplateLoader(new freemarker.ext.jakarta.servlet.WebappTemplateLoader(context, "templates"));
        cfg.setDefaultEncoding("UTF-8");
        cfg.setOutputEncoding("UTF-8");
        cfg.setOutputFormat(HTMLOutputFormat.INSTANCE);
        cfg.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        cfg.setLogTemplateExceptions(true);
        cfg.setWrapUncheckedExceptions(true);
        try {
            cfg.setSetting("number_format", "computer");
        } catch (Exception ex) {
            // keep the default number format
        }
        configuration = cfg;
    }

    /**
     * Renders a template and returns the complete output. Nothing is written
     * to the response until the rendering has succeeded, so a template error
     * can never produce a half-written page.
     */
    public String render(String templateName, Map<String, Object> model) throws IOException, Exception {
        Configuration cfg = configuration;
        if (cfg == null) {
            throw new IllegalStateException("TemplateManager not initialised");
        }
        Template template = cfg.getTemplate(templateName + ".ftl.html");
        StringWriter out = new StringWriter(4096);
        template.process(model, out);
        return out.toString();
    }
}
