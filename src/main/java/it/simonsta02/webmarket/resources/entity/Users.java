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
 * A registered user: administrator, purchaser or technician.
 *
 * @author sims
 */
@Entity
@Table(name = "Users")
@NamedQueries({
    @NamedQuery(name = "Users.findAll", query = "SELECT u FROM Users u ORDER BY u.email"),
    @NamedQuery(name = "Users.findByEmail", query = "SELECT u FROM Users u WHERE u.email = :email"),
    @NamedQuery(name = "Users.findByRole", query = "SELECT u FROM Users u WHERE u.role = :role ORDER BY u.email")})
public class Users implements Serializable {

    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_PURCHASER = "purchaser";
    public static final String ROLE_TECHNICIAN = "technician";

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    private Integer userId;

    @Basic(optional = false)
    @Column(nullable = false, unique = true)
    private String email;

    @Basic(optional = false)
    @Column(name = "passwordHash", nullable = false)
    private String passwordHash;

    @Basic(optional = false)
    @Column(nullable = false)
    private String sex = "o";

    private String pfp;

    @Basic(optional = false)
    @Column(nullable = false)
    private String role = ROLE_PURCHASER;

    public Users() {
    }

    public Users(String email, String passwordHash, String sex, String role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.sex = sex;
        this.role = role;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getSex() {
        return sex;
    }

    public void setSex(String sex) {
        this.sex = sex;
    }

    public String getPfp() {
        return pfp;
    }

    public void setPfp(String pfp) {
        this.pfp = pfp;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isAdministrator() {
        return ROLE_ADMIN.equals(role);
    }

    public boolean isTechnician() {
        return ROLE_TECHNICIAN.equals(role);
    }

    public boolean isPurchaser() {
        return ROLE_PURCHASER.equals(role);
    }

    /* Aliases kept so that the templates can use ${user.isAdmin} etc. */
    public boolean getIsAdmin() {
        return isAdministrator();
    }

    public boolean getIsTechnician() {
        return isTechnician();
    }

    public boolean getIsCustomer() {
        return isPurchaser();
    }

    public String getRoleLabel() {
        if (isAdministrator()) {
            return "Administrator";
        }
        if (isTechnician()) {
            return "Technician";
        }
        return "Purchaser";
    }

    @Override
    public int hashCode() {
        return userId != null ? userId.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof Users other)) {
            return false;
        }
        return this.userId != null && this.userId.equals(other.userId);
    }

    @Override
    public String toString() {
        return "Users[ userId=" + userId + ", email=" + email + ", role=" + role + " ]";
    }
}
