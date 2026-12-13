package LLD_CaseStudies.Splitwise.Enums;

/** Version 1 settles instantly, so every Settlement is COMPLETED. PENDING/FAILED are for a later payment-gateway extension. */
public enum SettlementStatus {
    PENDING, COMPLETED, FAILED
}
