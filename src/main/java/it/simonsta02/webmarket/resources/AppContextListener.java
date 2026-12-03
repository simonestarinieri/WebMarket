package it.simonsta02.webmarket.resources;

import it.simonsta02.webmarket.resources.view.TemplateManager;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

/**
 * Initialises the shared resources (EntityManagerFactory, FreeMarker
 * configuration, mail executor) when the application starts and releases
 * them when it is stopped.
 *
 * @author sims
 */
public class AppContextListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        EMF.init();
        TemplateManager.getInstance().init(sce.getServletContext());
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        MailHandler.getInstance().shutdown();
        EMF.close();
    }
}
