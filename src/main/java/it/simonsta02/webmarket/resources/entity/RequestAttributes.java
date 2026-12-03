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
 * The value requested by the purchaser for one attribute of the request.
 * A null value means "indifferent".
 *
 * @author sims
 */
@Entity
@Table(name = "RequestAttributes")
@NamedQueries({
    @NamedQuery(name = "RequestAttributes.findByRequest", query = "SELECT ra FROM RequestAttributes ra WHERE ra.requestId = :requestId ORDER BY ra.requestAttributeId")})
public class RequestAttributes implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    private Integer requestAttributeId;

    @Basic(optional = false)
    @Column(name = "requestId", nullable = false)
    private Integer requestId;

    @Basic(optional = false)
    @Column(name = "attributeId", nullable = false)
    private Integer attributeId;

    private String value;

    public RequestAttributes() {
    }

    public RequestAttributes(Integer requestId, Integer attributeId, String value) {
        this.requestId = requestId;
        this.attributeId = attributeId;
        this.value = value;
    }

    public Integer getRequestAttributeId() {
        return requestAttributeId;
    }

    public void setRequestAttributeId(Integer requestAttributeId) {
        this.requestAttributeId = requestAttributeId;
    }

    public Integer getRequestId() {
        return requestId;
    }

    public void setRequestId(Integer requestId) {
        this.requestId = requestId;
    }

    public Integer getAttributeId() {
        return attributeId;
    }

    public void setAttributeId(Integer attributeId) {
        this.attributeId = attributeId;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public boolean isIndifferent() {
        return value == null || value.isBlank();
    }

    @Override
    public int hashCode() {
        return requestAttributeId != null ? requestAttributeId.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof RequestAttributes other)) {
            return false;
        }
        return this.requestAttributeId != null
                && this.requestAttributeId.equals(other.requestAttributeId);
    }

    @Override
    public String toString() {
        return "RequestAttributes[ id=" + requestAttributeId + ", value=" + value + " ]";
    }
}
