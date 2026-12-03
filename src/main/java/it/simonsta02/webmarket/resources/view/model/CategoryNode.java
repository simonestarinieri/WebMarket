package it.simonsta02.webmarket.resources.view.model;

import it.simonsta02.webmarket.resources.entity.Attributes;
import java.util.ArrayList;
import java.util.List;

/**
 * View model of a node of the category tree.
 *
 * @author sims
 */
public class CategoryNode {

    private final Integer categoryId;
    private final String title;
    private final String path;
    private final List<CategoryNode> children = new ArrayList<>();
    private final List<Attributes> attributes = new ArrayList<>();

    public CategoryNode(Integer categoryId, String title, String path) {
        this.categoryId = categoryId;
        this.title = title;
        this.path = path == null || path.isBlank() ? title : path + " > " + title;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public String getTitle() {
        return title;
    }

    public String getPath() {
        return path;
    }

    public List<CategoryNode> getChildren() {
        return children;
    }

    public List<Attributes> getAttributes() {
        return attributes;
    }

    public boolean isLeaf() {
        return children.isEmpty();
    }

    public boolean isRequiresAttributes() {
        return !attributes.isEmpty();
    }

    public boolean isSelectable() {
        return children.isEmpty() && !attributes.isEmpty();
    }

    @Override
    public String toString() {
        return "CategoryNode[ " + path + " ]";
    }
}
