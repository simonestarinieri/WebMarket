package it.simonsta02.webmarket.resources.view;

import it.simonsta02.webmarket.resources.EMF;
import it.simonsta02.webmarket.resources.Encrypter;
import it.simonsta02.webmarket.resources.NotificationService;
import it.simonsta02.webmarket.resources.entity.Attributes;
import it.simonsta02.webmarket.resources.entity.Categories;
import it.simonsta02.webmarket.resources.entity.Users;
import it.simonsta02.webmarket.resources.view.model.AttributeOption;
import it.simonsta02.webmarket.resources.view.model.CategoryNode;
import it.simonsta02.webmarket.resources.view.model.CategoryTree;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.TypedQuery;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Administrator dashboard: registration of purchasers and technicians,
 * creation of categories and of their attributes.
 *
 * @author sims
 */
public class Admin extends BaseServlet {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");
    private static final Pattern PASSWORD =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9]).{8,}$");

    @Override
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Users admin = requireRole(request, response, Users.ROLE_ADMIN);
        if (admin == null) {
            return;
        }
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            String action = textOrEmpty(request, "action");
            switch (action) {
                case "addUser" -> addUser(request);
                case "addCategory" -> addCategory(request);
                case "addAttribute" -> addAttribute(request);
                default -> {
                }
            }
            if (request.getAttribute("formError") == null) {
                redirect(request, response, "/Admin");
                return;
            }
        }
        Map<String, Object> model = model(request);
        consumeFlash(request, model);
        Object formError = request.getAttribute("formError");
        if (formError != null) {
            model.put("error", formError);
        }
        fillModel(model);
        render(request, response, model, "Admin");
    }

    private void fillModel(Map<String, Object> model) {
        EntityManager em = EMF.create();
        try {
            List<Users> users = em.createNamedQuery("Users.findAll", Users.class).getResultList();
            List<Categories> categories = em.createNamedQuery("Categories.findAll", Categories.class).getResultList();
            List<Attributes> attributes = em.createNamedQuery("Attributes.findAll", Attributes.class).getResultList();
            List<CategoryNode> tree = CategoryTree.build(categories, attributes);
            List<CategoryNode> flat = new ArrayList<>();
            flatten(tree, flat);
            List<AttributeOption> attributeRows = new ArrayList<>();
            for (Attributes attribute : attributes) {
                attributeRows.add(new AttributeOption(attribute.getAttributeId(), attribute.getName(),
                        CategoryTree.path(categories, attribute.getCategoryId())));
            }
            model.put("users", users);
            model.put("categoryTree", tree);
            model.put("categories", flat);
            model.put("attributeRows", attributeRows);
        } catch (RuntimeException ex) {
            log(ex);
            model.put("error", "The data could not be loaded. Please try again.");
        } finally {
            em.close();
        }
    }

    private void flatten(List<CategoryNode> nodes, List<CategoryNode> out) {
        for (CategoryNode node : nodes) {
            out.add(node);
            flatten(node.getChildren(), out);
        }
    }

    private void addUser(HttpServletRequest request) {
        String email = text(request, "usrEmail");
        String password = request.getParameter("usrPwd");
        String sex = textOrEmpty(request, "usrSex");
        String role = textOrEmpty(request, "usrRole");
        if (email == null || !EMAIL.matcher(email).matches()) {
            request.setAttribute("formError", "Please enter a valid e-mail address.");
            return;
        }
        if (password == null || !PASSWORD.matcher(password).matches()) {
            request.setAttribute("formError", "The password must be at least 8 characters long and "
                    + "contain a lowercase letter, an uppercase letter and a digit.");
            return;
        }
        if (!"m".equals(sex) && !"f".equals(sex) && !"o".equals(sex)) {
            request.setAttribute("formError", "Please select a valid gender.");
            return;
        }
        if (!Users.ROLE_PURCHASER.equals(role) && !Users.ROLE_TECHNICIAN.equals(role)) {
            request.setAttribute("formError", "Please select a valid role.");
            return;
        }
        email = email.toLowerCase(Locale.ROOT);

        EntityManager em = EMF.create();
        try {
            TypedQuery<Users> query = em.createNamedQuery("Users.findByEmail", Users.class);
            query.setParameter("email", email);
            try {
                query.getSingleResult();
                request.setAttribute("formError", "The e-mail address " + email + " is already registered.");
                return;
            } catch (NoResultException expected) {
                // not registered yet
            }
            em.getTransaction().begin();
            Users user = new Users(email, Encrypter.getInstance().hashPassword(password), sex, role);
            user.setPfp(switch (sex) {
                case "m" -> "img/default/mdef.jpg";
                case "f" -> "img/default/fdef.jpg";
                default -> "img/default/odef.jpg";
            });
            em.persist(user);
            em.getTransaction().commit();
            flash(request, "The " + user.getRoleLabel().toLowerCase(Locale.ROOT)
                    + " account " + email + " has been created.");
            try {
                it.simonsta02.webmarket.resources.MailHandler.getInstance().send(email,
                        "[WebMarket] Account created",
                        it.simonsta02.webmarket.resources.MailPageHandler.createPage(
                                "Your WebMarket account has been created",
                                "An " + user.getRoleLabel().toLowerCase(Locale.ROOT)
                                + " account has been created for this address. "
                                + "Your password has been communicated to you separately.",
                                it.simonsta02.webmarket.resources.MailPageHandler.baseUrl(),
                                "Open WebMarket"));
            } catch (RuntimeException ignored) {
                // e-mail delivery is best effort
            }
        } catch (RuntimeException ex) {
            log(ex);
            request.setAttribute("formError", "The account could not be created. Please try again.");
        } finally {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            em.close();
        }
    }

    private void addCategory(HttpServletRequest request) {
        String title = text(request, "categoryTitle");
        Integer parentId = integer(request, "category");
        if (title == null || title.length() > 255) {
            request.setAttribute("formError", "Please enter a category title (maximum 255 characters).");
            return;
        }
        EntityManager em = EMF.create();
        try {
            em.getTransaction().begin();
            if (parentId != null) {
                Categories parent = em.find(Categories.class, parentId);
                if (parent == null) {
                    em.getTransaction().rollback();
                    request.setAttribute("formError", "The selected parent category does not exist.");
                    return;
                }
                Long attributes = em.createQuery(
                        "SELECT COUNT(a) FROM Attributes a WHERE a.categoryId = :id", Long.class)
                        .setParameter("id", parentId).getSingleResult();
                if (attributes > 0) {
                    em.getTransaction().rollback();
                    request.setAttribute("formError", "The category \"" + parent.getTitle()
                            + "\" already has attributes, so it cannot have sub-categories.");
                    return;
                }
            }
            Long duplicates = em.createQuery(
                    "SELECT COUNT(c) FROM Categories c WHERE LOWER(c.title) = LOWER(:title) "
                    + "AND ((:parent IS NULL AND c.superCategory IS NULL) OR c.superCategory = :parent)",
                    Long.class)
                    .setParameter("title", title)
                    .setParameter("parent", parentId)
                    .getSingleResult();
            if (duplicates > 0) {
                em.getTransaction().rollback();
                request.setAttribute("formError", "A category with this title already exists here.");
                return;
            }
            em.persist(new Categories(title, parentId));
            em.getTransaction().commit();
            flash(request, "The category \"" + title + "\" has been created.");
        } catch (RuntimeException ex) {
            log(ex);
            request.setAttribute("formError", "The category could not be created. Please try again.");
        } finally {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            em.close();
        }
    }

    private void addAttribute(HttpServletRequest request) {
        String name = text(request, "attributeName");
        Integer categoryId = integer(request, "attributeCategory");
        if (name == null || name.length() > 255) {
            request.setAttribute("formError", "Please enter an attribute name (maximum 255 characters).");
            return;
        }
        if (categoryId == null) {
            request.setAttribute("formError", "Please select the category the attribute belongs to.");
            return;
        }
        EntityManager em = EMF.create();
        try {
            em.getTransaction().begin();
            Categories category = em.find(Categories.class, categoryId);
            if (category == null) {
                em.getTransaction().rollback();
                request.setAttribute("formError", "The selected category does not exist.");
                return;
            }
            Long children = em.createQuery(
                    "SELECT COUNT(c) FROM Categories c WHERE c.superCategory = :id", Long.class)
                    .setParameter("id", categoryId).getSingleResult();
            if (children > 0) {
                em.getTransaction().rollback();
                request.setAttribute("formError", "Attributes can only be added to leaf categories.");
                return;
            }
            Long duplicates = em.createQuery(
                    "SELECT COUNT(a) FROM Attributes a WHERE a.categoryId = :id "
                    + "AND LOWER(a.name) = LOWER(:name)", Long.class)
                    .setParameter("id", categoryId)
                    .setParameter("name", name)
                    .getSingleResult();
            if (duplicates > 0) {
                em.getTransaction().rollback();
                request.setAttribute("formError", "This category already has an attribute with this name.");
                return;
            }
            em.persist(new Attributes(name, categoryId));
            em.getTransaction().commit();
            flash(request, "The attribute \"" + name + "\" has been added to \""
                    + category.getTitle() + "\".");
        } catch (RuntimeException ex) {
            log(ex);
            request.setAttribute("formError", "The attribute could not be created. Please try again.");
        } finally {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            em.close();
        }
    }

    @SuppressWarnings("unused")
    private List<Users> technicians(EntityManager em) {
        return NotificationService.technicians(em);
    }
}
