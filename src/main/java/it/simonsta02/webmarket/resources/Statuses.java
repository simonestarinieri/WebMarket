package it.simonsta02.webmarket.resources;

/**
 * Workflow constants and human readable labels.
 *
 * @author sims
 */
public final class Statuses {

    public static final String PENDING = "pending";
    public static final String ASSIGNED = "assigned";
    public static final String AWAITING_DECISION = "awaiting_decision";
    public static final String APPROVED = "approved";
    public static final String ORDERED = "ordered";
    public static final String CLOSED = "closed";

    public static final String OUTCOME_ACCEPTED = "accepted";
    public static final String OUTCOME_NON_COMPLIANT = "non_compliant";
    public static final String OUTCOME_NOT_WORKING = "not_working";

    private Statuses() {
    }

    public static String label(String status) {
        if (status == null) {
            return "Unknown";
        }
        return switch (status) {
            case PENDING -> "New, not assigned yet";
            case ASSIGNED -> "Assigned to a technician";
            case AWAITING_DECISION -> "Proposal waiting for the purchaser's decision";
            case APPROVED -> "Proposal approved";
            case ORDERED -> "Ordered";
            case CLOSED -> "Closed";
            default -> status;
        };
    }

    public static String shortLabel(String status) {
        if (status == null) {
            return "Unknown";
        }
        return switch (status) {
            case PENDING -> "Pending";
            case ASSIGNED -> "Assigned";
            case AWAITING_DECISION -> "Awaiting decision";
            case APPROVED -> "Approved";
            case ORDERED -> "Ordered";
            case CLOSED -> "Closed";
            default -> status;
        };
    }

    public static String outcomeLabel(String outcome) {
        if (outcome == null) {
            return "";
        }
        return switch (outcome) {
            case OUTCOME_ACCEPTED -> "Product accepted";
            case OUTCOME_NON_COMPLIANT -> "Rejected: not compliant";
            case OUTCOME_NOT_WORKING -> "Rejected: not working";
            default -> outcome;
        };
    }

    public static boolean isClosed(String status) {
        return CLOSED.equals(status);
    }

    public static boolean isValidOutcome(String outcome) {
        return OUTCOME_ACCEPTED.equals(outcome)
                || OUTCOME_NON_COMPLIANT.equals(outcome)
                || OUTCOME_NOT_WORKING.equals(outcome);
    }

    public static boolean isValidStatus(String status) {
        return PENDING.equals(status) || ASSIGNED.equals(status)
                || AWAITING_DECISION.equals(status) || APPROVED.equals(status)
                || ORDERED.equals(status) || CLOSED.equals(status);
    }
}
