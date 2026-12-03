package it.simonsta02.webmarket.resources.view.model;

/**
 * An attribute together with the path of the category it belongs to,
 * used by the administration page.
 *
 * @author sims
 */
public class AttributeOption {

    private final Integer attributeId;
    private final String name;
    private final String categoryPath;

    public AttributeOption(Integer attributeId, String name, String categoryPath) {
        this.attributeId = attributeId;
        this.name = name;
        this.categoryPath = categoryPath;
    }

    public Integer getAttributeId() {
        return attributeId;
    }

    public String getName() {
        return name;
    }

    public String getCategoryPath() {
        return categoryPath;
    }
}
