package it.simonsta02.webmarket.resources;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * Holds the single EntityManagerFactory of the web application.
 * Creating an EntityManagerFactory is extremely expensive: it must be
 * created once at startup (see AppContextListener) and shared.
 *
 * @author sims
 */
public final class EMF {

    private static volatile EntityManagerFactory factory;

    private EMF() {
    }

    public static synchronized void init() {
        if (factory == null || !factory.isOpen()) {
            factory = Persistence.createEntityManagerFactory("WebMarketPU");
        }
    }

    public static EntityManagerFactory get() {
        if (factory == null || !factory.isOpen()) {
            init();
        }
        return factory;
    }

    public static EntityManager create() {
        return get().createEntityManager();
    }

    public static synchronized void close() {
        if (factory != null && factory.isOpen()) {
            factory.close();
        }
        factory = null;
    }
}
