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
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * The purchase proposal inserted by the technician in charge: an actual
 * product found outside the system that satisfies the request.
 * Every re-submission after a rejection creates a new revision.
 *
 * @author sims
 */
@Entity
@Table(name = "Proposals")
@NamedQueries({
    @NamedQuery(name = "Proposals.findByRequest", query = "SELECT p FROM Proposals p WHERE p.requestId = :requestId ORDER BY p.revision DESC"),
    @NamedQuery(name = "Proposals.findCurrent", query = "SELECT p FROM Proposals p WHERE p.requestId = :requestId ORDER BY p.revision DESC"),
    @NamedQuery(name = "Proposals.countByRequest", query = "SELECT COUNT(p) FROM Proposals p WHERE p.requestId = :requestId")})
public class Proposals implements Serializable {

    public static final String STATUS_SUBMITTED = "submitted";
    public static final String STATUS_ACCEPTED = "accepted";
    public static final String STATUS_REJECTED = "rejected";

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    private Integer proposalId;

    @Basic(optional = false)
    @Column(name = "requestId", nullable = false)
    private Integer requestId;

    @Basic(optional = false)
    @Column(nullable = false)
    private int revision = 1;

    @Basic(optional = false)
    @Column(nullable = false)
    private String producer;

    @Basic(optional = false)
    @Column(nullable = false)
    private String productName;

    @Basic(optional = false)
    @Column(nullable = false)
    private String productCode;

    @Basic(optional = false)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Basic(optional = false)
    @Column(nullable = false, length = 512)
    private String url;

    @Lob
    private String description;

    @Lob
    private String notes;

    @Basic(optional = false)
    @Column(name = "createdBy", nullable = false)
    private Integer createdBy;

    @Basic(optional = false)
    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = false)
    private Date creationTime;

    @Basic(optional = false)
    @Column(nullable = false)
    private String status = STATUS_SUBMITTED;

    @Lob
    private String rejectionReason;

    @Temporal(TemporalType.TIMESTAMP)
    private Date decisionTime;

    public Proposals() {
    }

    public Integer getProposalId() {
        return proposalId;
    }

    public void setProposalId(Integer proposalId) {
        this.proposalId = proposalId;
    }

    public Integer getRequestId() {
        return requestId;
    }

    public void setRequestId(Integer requestId) {
        this.requestId = requestId;
    }

    public int getRevision() {
        return revision;
    }

    public void setRevision(int revision) {
        this.revision = revision;
    }

    public String getProducer() {
        return producer;
    }

    public void setProducer(String producer) {
        this.producer = producer;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Integer getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Integer createdBy) {
        this.createdBy = createdBy;
    }

    public Date getCreationTime() {
        return creationTime;
    }

    public void setCreationTime(Date creationTime) {
        this.creationTime = creationTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public Date getDecisionTime() {
        return decisionTime;
    }

    public void setDecisionTime(Date decisionTime) {
        this.decisionTime = decisionTime;
    }

    public boolean isSubmitted() {
        return STATUS_SUBMITTED.equals(status);
    }

    public boolean isAccepted() {
        return STATUS_ACCEPTED.equals(status);
    }

    public boolean isRejected() {
        return STATUS_REJECTED.equals(status);
    }

    @Override
    public int hashCode() {
        return proposalId != null ? proposalId.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof Proposals other)) {
            return false;
        }
        return this.proposalId != null && this.proposalId.equals(other.proposalId);
    }

    @Override
    public String toString() {
        return "Proposals[ proposalId=" + proposalId + ", revision=" + revision + " ]";
    }
}
