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
import java.util.Date;

/**
 * An in-application notification addressed to one user. The dashboards
 * highlight the unread ones; an e-mail is sent as well when SMTP is
 * configured.
 *
 * @author sims
 */
@Entity
@Table(name = "Notifications")
@NamedQueries({
    @NamedQuery(name = "Notifications.findRecent", query = "SELECT n FROM Notifications n WHERE n.userId = :userId ORDER BY n.creationTime DESC, n.notificationId DESC"),
    @NamedQuery(name = "Notifications.countUnread", query = "SELECT COUNT(n) FROM Notifications n WHERE n.userId = :userId AND n.readTime IS NULL"),
    @NamedQuery(name = "Notifications.markAllRead", query = "UPDATE Notifications n SET n.readTime = :now WHERE n.userId = :userId AND n.readTime IS NULL")})
public class Notifications implements Serializable {

    public static final String TYPE_REQUEST_CREATED = "request_created";
    public static final String TYPE_REQUEST_ASSIGNED = "request_assigned";
    public static final String TYPE_PROPOSAL_SUBMITTED = "proposal_submitted";
    public static final String TYPE_PROPOSAL_ACCEPTED = "proposal_accepted";
    public static final String TYPE_PROPOSAL_REJECTED = "proposal_rejected";
    public static final String TYPE_ORDERED = "ordered";
    public static final String TYPE_CLOSED = "closed";

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    private Integer notificationId;

    @Basic(optional = false)
    @Column(name = "userId", nullable = false)
    private Integer userId;

    @Column(name = "requestId")
    private Integer requestId;

    @Basic(optional = false)
    @Column(nullable = false)
    private String type;

    @Basic(optional = false)
    @Lob
    @Column(nullable = false)
    private String message;

    @Basic(optional = false)
    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = false)
    private Date creationTime;

    @Temporal(TemporalType.TIMESTAMP)
    private Date readTime;

    public Notifications() {
    }

    public Notifications(Integer userId, Integer requestId, String type, String message, Date creationTime) {
        this.userId = userId;
        this.requestId = requestId;
        this.type = type;
        this.message = message;
        this.creationTime = creationTime;
    }

    public Integer getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(Integer notificationId) {
        this.notificationId = notificationId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getRequestId() {
        return requestId;
    }

    public void setRequestId(Integer requestId) {
        this.requestId = requestId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Date getCreationTime() {
        return creationTime;
    }

    public void setCreationTime(Date creationTime) {
        this.creationTime = creationTime;
    }

    public Date getReadTime() {
        return readTime;
    }

    public void setReadTime(Date readTime) {
        this.readTime = readTime;
    }

    public boolean isUnread() {
        return readTime == null;
    }

    @Override
    public int hashCode() {
        return notificationId != null ? notificationId.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof Notifications other)) {
            return false;
        }
        return this.notificationId != null
                && this.notificationId.equals(other.notificationId);
    }

    @Override
    public String toString() {
        return "Notifications[ id=" + notificationId + ", type=" + type + " ]";
    }
}
