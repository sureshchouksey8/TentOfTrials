package com.tentoftrials.compliance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class RuleEngineTest {
    private final RuleEngine ruleEngine = new RuleEngine();

    @Test
    void kycFailsWhenStatusIsPending() {
        ComplianceAuditor.ComplianceResult result = ruleEngine.evaluate(
            "KYC",
            Map.of("user_id", "user-123", "kyc_status", "pending")
        );

        assertFalse(result.isCompliant());
        assertTrue(result.getSummary().contains("KYC check failed"));
        assertEquals(1, result.getViolations().size());
    }

    @Test
    void kycPassesWhenStatusIsCompleteAndUserIsNotPep() {
        ComplianceAuditor.ComplianceResult result = ruleEngine.evaluate(
            "KYC",
            Map.of("user_id", "user-456", "kyc_status", "complete", "is_pep", false)
        );

        assertTrue(result.isCompliant());
        assertTrue(result.getViolations().isEmpty());
        assertEquals("KYC check passed", result.getSummary());
    }

    @Test
    void kycFlagsPoliticallyExposedPersons() {
        ComplianceAuditor.ComplianceResult result = ruleEngine.evaluate(
            "KYC",
            Map.of("user_id", "user-789", "kyc_status", "complete", "is_pep", true)
        );

        assertFalse(result.isCompliant());
        assertTrue(result.getSummary().contains("KYC check failed"));
        assertEquals(1, result.getViolations().size());
    }

    @Test
    void amlFlagsTransactionsAboveThreshold() {
        ComplianceAuditor.ComplianceResult result = ruleEngine.evaluate(
            "AML",
            Map.of("transaction_amount", 10000.01)
        );

        assertFalse(result.isCompliant());
        assertTrue(result.getSummary().contains("AML flagged"));
    }

    @Test
    void amlAllowsTransactionsAtThreshold() {
        ComplianceAuditor.ComplianceResult result = ruleEngine.evaluate(
            "AML",
            Map.of("transaction_amount", 10000.00)
        );

        assertTrue(result.isCompliant());
        assertTrue(result.getViolations().isEmpty());
        assertEquals("AML check passed", result.getSummary());
    }

    @Test
    void legacyStubRulesRemainAssumedCompliant() {
        ComplianceAuditor.ComplianceResult mifid = ruleEngine.evaluate("MIFID_II_REPORTING", Map.of());
        ComplianceAuditor.ComplianceResult reserve = ruleEngine.evaluate("SEC_RULE_15c3_3", Map.of());
        ComplianceAuditor.ComplianceResult position = ruleEngine.evaluate("POSITION_LIMIT", Map.of());
        ComplianceAuditor.ComplianceResult dayTrading = ruleEngine.evaluate("DAY_TRADING", Map.of());

        assertTrue(mifid.isCompliant());
        assertTrue(reserve.isCompliant());
        assertTrue(position.isCompliant());
        assertTrue(dayTrading.isCompliant());
    }

    @Test
    void unknownCheckTypeStillAssumesComplianceForLegacyCompatibility() {
        ComplianceAuditor.ComplianceResult result = ruleEngine.evaluate(
            "UNIMPLEMENTED_LEGACY_RULE",
            Map.of()
        );

        assertTrue(result.isCompliant());
        assertTrue(result.getViolations().isEmpty());
        assertEquals("Unknown check type: assuming compliant", result.getSummary());
    }
}
