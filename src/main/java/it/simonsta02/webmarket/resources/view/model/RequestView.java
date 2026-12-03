package it.simonsta02.webmarket.resources.view.model;

import it.simonsta02.webmarket.resources.Statuses;
import it.simonsta02.webmarket.resources.entity.Categories;
import it.simonsta02.webmarket.resources.entity.Proposals;
import it.simonsta02.webmarket.resources.entity.Requests;
import it.simonsta02.webmarket.resources.entity.Users;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.Date;
import java.util.List;

/**
 * Row of a dashboard: a request enriched with the data needed to display
 * it (category path, people involved, current proposal, highlight flag).
 *
 * @author sims
 */
public class RequestView {

    private final Requests request;
    private final String categoryPath;
    private final String creatorEmail;
    private final String managerEmail;
    private final Proposals currentProposal;
    private boolean highlight;
    private String highlightReason = "";

    private RequestView(Requests request, String categoryPath, String creatorEmail,
            String managerEmail, Proposals currentProposal) {
        this.request = request;
        this.categoryPath = categoryPath;
        this.creatorEmail = creatorEmail;
        this.managerEmail = managerEmail;
        this.currentProposal = currentProposal;
    }

    public static RequestView of(EntityManager em, Requests request, List<Categories> categories) {
        Users creator = em.find(Users.class, request.getCreatedBy());
        Users manager = request.getManagedBy() == null ? null
                : em.find(Users.class, request.getManagedBy());
        return new RequestView(request,
                CategoryTree.path(categories, request.getCategoryId()),
                creator == null ? "?" : creator.getEmail(),
                manager == null ? null : manager.getEmail(),
                currentProposal(em, request.getRequestId()));
    }

    public static Proposals currentProposal(EntityManager em, Integer requestId) {
        TypedQuery<Proposals> query = em.createNamedQuery("Proposals.findByRequest", Proposals.class);
        query.setParameter("requestId", requestId);
        query.setMaxResults(1);
        List<Proposals> proposals = query.getResultList();
        return proposals.isEmpty() ? null : proposals.get(0);
    }

    public Integer getRequestId() {
        return request.getRequestId();
    }

    public String getStatus() {
        return request.getStatus();
    }

    public String getStatusLabel() {
        return Statuses.shortLabel(request.getStatus());
    }

    public String getFullStatusLabel() {
        return Statuses.label(request.getStatus());
    }

    public String getOutcomeLabel() {
        return Statuses.outcomeLabel(request.getOutcome());
    }

    public String getCategoryPath() {
        return categoryPath;
    }

    public String getCreatorEmail() {
        return creatorEmail;
    }

    public String getManagerEmail() {
        return managerEmail;
    }

    public Date getCreationTime() {
        return request.getCreationTime();
    }

    public Date getUpdateTime() {
        return request.getUpdateTime();
    }

    public boolean isClosed() {
        return Statuses.isClosed(request.getStatus());
    }

    public Proposals getCurrentProposal() {
        return currentProposal;
    }

    public boolean isHasProposal() {
        return currentProposal != null;
    }

    public String getProposalStatus() {
        return currentProposal == null ? "" : currentProposal.getStatus();
    }

    public boolean isProposalRejected() {
        return currentProposal != null && currentProposal.isRejected();
    }

    public boolean isProposalAccepted() {
        return currentProposal != null && currentProposal.isAccepted();
    }

    public boolean isHighlight() {
        return highlight;
    }

    public void setHighlight(boolean highlight) {
        this.highlight = highlight;
    }

    public String getHighlightReason() {
        return highlightReason;
    }

    public void setHighlightReason(String highlightReason) {
        this.highlightReason = highlightReason == null ? "" : highlightReason;
    }
}
