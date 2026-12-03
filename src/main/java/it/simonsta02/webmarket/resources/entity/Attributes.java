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
 * A feature that a purchaser can require for the products of one leaf
 * category (e.g. "RAM" for "Notebooks").
 *
 * @author sims
 */
@Entity
@Table(name = "Attributes")
@NamedQueries({
    @NamedQuery(name = "Attributes.findAll", query = "SELECT a FROM Attributes a ORDER BY a.name"),
    @NamedQuery(name = "Attributes.findByCategory", query = "SELECT a FROM Attributes a WHERE a.categoryId = :categoryId ORDER BY a.name")})
public class Attributes implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    private Integer attributeId;

    @Basic(optional = false)
    @Column(nullable = false)
    private String name;

    @Basic(optional = false)
    @Column(name = "categoryId", nullable = false)
    private Integer categoryId;

    public Attributes() {
    }

    public Attributes(String name, Integer categoryId) {
        this.name = name;
        this.categoryId = categoryId;
    }

    public Integer getAttributeId() {
        return attributeId;
    }

    public void setAttributeId(Integer attributeId) {
        this.attributeId = attributeId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    @Override
    public int hashCode() {
        return attributeId != null ? attributeId.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof Attributes other)) {
            return false;
        }
        return this.attributeId != null && this.attributeId.equals(other.attributeId);
    }

    @Override
    public String toString() {
        return "Attributes[ attributeId=" + attributeId + ", name=" + name + " ]";
    }
}
