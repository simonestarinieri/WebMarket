package it.simonsta02.webmarket.resources.entity;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import java.io.Serializable;

/**
 * A product category. Categories may be arranged in a tree through
 * {@link #superCategory}; only leaf categories own attributes.
 *
 * @author sims
 */
@Entity
@Table(name = "Categories")
@NamedQueries({
    @NamedQuery(name = "Categories.findAll", query = "SELECT c FROM Categories c ORDER BY c.title"),
    @NamedQuery(name = "Categories.findByTitle", query = "SELECT c FROM Categories c WHERE c.title = :title")})
public class Categories implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    private Integer categoryId;

    @Basic(optional = false)
    @Column(nullable = false)
    private String title;

    @Column(name = "superCategory")
    private Integer superCategory;

    public Categories() {
    }

    public Categories(String title, Integer superCategory) {
        this.title = title;
        this.superCategory = superCategory;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getSuperCategory() {
        return superCategory;
    }

    public void setSuperCategory(Integer superCategory) {
        this.superCategory = superCategory;
    }

    @Override
    public int hashCode() {
        return categoryId != null ? categoryId.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof Categories other)) {
            return false;
        }
        return this.categoryId != null && this.categoryId.equals(other.categoryId);
    }

    @Override
    public String toString() {
        return "Categories[ categoryId=" + categoryId + ", title=" + title + " ]";
    }
}
