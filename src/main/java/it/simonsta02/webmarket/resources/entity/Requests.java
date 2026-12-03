package it.simonsta02.webmarket.resources.entity;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Version;
import java.io.Serializable;
import java.util.Date;

/**
 * The purchase request created by a purchaser.
 *
 * Lifecycle: pending -> assigned -> awaiting_decision -> approved
 * -> ordered -> closed; a rejected proposal moves the request back to
 * assigned (with the proposal marked as rejected).
 *
 * @author sims
 */
@Entity
@Table(name = "Requests")
@NamedQueries({
    @NamedQuery(name = "Requests.findAll", query = "SELECT r FROM Requests r"),
    @NamedQuery(name = "Requests.findByCreator", query = "SELECT r FROM Requests r WHERE r.createdBy = :createdBy ORDER BY r.creationTime DESC"),
    @NamedQuery(name = "Requests.findByManager", query = "SELECT r FROM Requests r WHERE r.managedBy = :managedBy ORDER BY r.creationTime DESC"),
    @NamedQuery(name = "Requests.findUnassigned", query = "SELECT r FROM Requests r WHERE r.managedBy IS NULL AND r.status = 'pending' ORDER BY r.creationTime"),
    @NamedQuery(name = "Requests.findByStatus", query = "SELECT r FROM Requests r WHERE r.status = :status ORDER BY r.creationTime DESC")})
public class Requests implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    private Integer requestId;

    @Basic(optional = false)
    @Column(name = "createdBy", nullable = false)
    private Integer createdBy;

    @Column(name = "managedBy")
    private Integer managedBy;

    @Basic(optional = false)
    @Column(name = "categoryId", nullable = false)
    private Integer categoryId;

    @Lob
    private String note;

    @Basic(optional = false)
    @Column(nullable = false)
    private String status = "pending";

    private String outcome;

    @Lob
    private String outcomeNote;

    @Basic(optional = false)
    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = false)
    private Date creationTime;

    @Basic(optional = false)
    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = false)
    private Date updateTime;

    @Temporal(TemporalType.TIMESTAMP)
    private Date orderTime;

    @Temporal(TemporalType.TIMESTAMP)
    private Date closureTime;

    @Version
    private int version;

    public Requests() {
    }

    public Requests(Integer createdBy, Integer categoryId, String note, Date creationTime) {
        this.createdBy = createdBy;
        this.categoryId = categoryId;
        this.note = note;
        this.creationTime = creationTime;
        this.updateTime = creationTime;
        this.status = "pending";
    }

    public Integer getRequestId() {
        return requestId;
    }

    public void setRequestId(Integer requestId) {
        this.requestId = requestId;
    }

    public Integer getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Integer createdBy) {
        this.createdBy = createdBy;
    }

    public Integer getManagedBy() {
        return managedBy;
    }

    public void setManagedBy(Integer managedBy) {
        this.managedBy = managedBy;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getOutcome() {
        return outcome;
    }

    public void setOutcome(String outcome) {
        this.outcome = outcome;
    }

    public String getOutcomeNote() {
        return outcomeNote;
    }

    public void setOutcomeNote(String outcomeNote) {
        this.outcomeNote = outcomeNote;
    }

    public Date getCreationTime() {
        return creationTime;
    }

    public void setCreationTime(Date creationTime) {
        this.creationTime = creationTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public Date getOrderTime() {
        return orderTime;
    }

    public void setOrderTime(Date orderTime) {
        this.orderTime = orderTime;
    }

    public Date getClosureTime() {
        return closureTime;
    }

    public void setClosureTime(Date closureTime) {
        this.closureTime = closureTime;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    @Override
    public int hashCode() {
        return requestId != null ? requestId.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof Requests other)) {
            return false;
        }
        return this.requestId != null && this.requestId.equals(other.requestId);
    }

    @Override
    public String toString() {
        return "Requests[ requestId=" + requestId + ", status=" + status + " ]";
    }
}
