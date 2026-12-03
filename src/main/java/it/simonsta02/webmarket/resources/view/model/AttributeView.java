package it.simonsta02.webmarket.resources.view.model;

/**
 * One requested attribute of a purchase request. A null/blank value means
 * that the purchaser is indifferent about it.
 *
 * @author sims
 */
public class AttributeView {

    private final String name;
    private final String value;

    public AttributeView(String name, String value) {
        this.name = name;
        this.value = value;
    }

    public String getName() {
        return name;
    }

    public String getValue() {
        return value;
    }

    public boolean isIndifferent() {
        return value == null || value.isBlank();
    }

    public String getDisplayValue() {
        return isIndifferent() ? "Indifferent" : value;
    }
}
