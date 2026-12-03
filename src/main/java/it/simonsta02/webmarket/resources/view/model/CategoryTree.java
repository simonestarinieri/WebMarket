package it.simonsta02.webmarket.resources.view.model;

import it.simonsta02.webmarket.resources.entity.Attributes;
import it.simonsta02.webmarket.resources.entity.Categories;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the category tree used by the purchaser form and by the admin
 * page, and resolves the full path of a category.
 *
 * @author sims
 */
public final class CategoryTree {

    private CategoryTree() {
    }

    public static List<CategoryNode> build(List<Categories> categories, List<Attributes> attributes) {
        Map<Integer, Categories> byId = new HashMap<>();
        for (Categories category : categories) {
            byId.put(category.getCategoryId(), category);
        }

        Map<Integer, CategoryNode> nodes = new HashMap<>();
        List<CategoryNode> roots = new ArrayList<>();
        for (Categories category : categories) {
            nodes.put(category.getCategoryId(),
                    new CategoryNode(category.getCategoryId(), category.getTitle(),
                            parentPath(byId, category)));
        }
        for (Categories category : categories) {
            CategoryNode node = nodes.get(category.getCategoryId());
            Integer parentId = category.getSuperCategory();
            if (parentId != null && nodes.containsKey(parentId)) {
                nodes.get(parentId).getChildren().add(node);
            } else {
                roots.add(node);
            }
        }
        for (Attributes attribute : attributes) {
            CategoryNode node = nodes.get(attribute.getCategoryId());
            if (node != null) {
                node.getAttributes().add(attribute);
            }
        }
        roots.sort(Comparator.comparing(CategoryNode::getTitle));
        return roots;
    }

    /**
     * Full path of one category (e.g. "Informatics > Computers > Notebooks").
     */
    public static String path(List<Categories> categories, Integer categoryId) {
        Map<Integer, Categories> byId = new HashMap<>();
        for (Categories category : categories) {
            byId.put(category.getCategoryId(), category);
        }
        Categories category = byId.get(categoryId);
        return category == null ? "" : parentPath(byId, category);
    }

    private static String parentPath(Map<Integer, Categories> byId, Categories category) {
        String title = category.getTitle();
        Integer parentId = category.getSuperCategory();
        int guard = 0;
        String prefix = "";
        while (parentId != null && guard++ < 32) {
            Categories parent = byId.get(parentId);
            if (parent == null) {
                break;
            }
            prefix = parent.getTitle() + " > " + prefix;
            parentId = parent.getSuperCategory();
        }
        return prefix + title;
    }
}
