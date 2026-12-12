package com.scentstation.service;

import com.scentstation.dto.response.*;
import com.scentstation.service.ReconciliationQueryService.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.scentstation.service.OrderIncidentClassifier.Code.*;

class OrderIncidentClassifierTest {
    private final LocalDateTime expiry = LocalDateTime.of(2026,12,5,23,40);
    private final BigDecimal price = new BigDecimal("5000");
    private final BigDecimal volume = new BigDecimal("0.12");
    private OrderResponse order(String status) {
        return new OrderResponse(1L,7L,2L,3L,4L,"Citrus Morning",price,"VND",status,expiry,expiry.minusMinutes(10),expiry);
    }
    private PaymentEvidence payment(LocalDateTime paidAt, BigDecimal amount) {
        return new PaymentEvidence(9L,"SUCCESS",amount,"VND","MOCK",paidAt);
    }
    private List<PaymentEvidence> valid() { return List.of(payment(expiry.minusSeconds(1),price)); }
    private CommandContext command(String status, String result, BigDecimal actual, List<DeviceEvidence> evidence, boolean more) {
        return new CommandContext(new DispenseCommandResponse(8L,"token",1L,2L,3L,"CUSTOMER_ORDER",volume,status,expiry,null,null,1,"Citrus Morning",null),
                result == null ? null : new DispenseExecutionResponse(10L,8L,result,null,expiry,actual),evidence,more);
    }
    @Test void expiredWithoutFundsDoesNotNeedReview() { assertEquals(NOT_IN_REVIEW, OrderIncidentClassifier.classify(order("EXPIRED"),null,List.of()).code()); }
    @Test void latePaymentTakesPriorityOverMissingCommand() { assertEquals(LATE_PAYMENT,OrderIncidentClassifier.classify(order("REVIEW"),null,List.of(payment(expiry,price))).code()); }
    @Test void missingCommandDoesNotAuthorizeSynchronization() { var r=OrderIncidentClassifier.classify(order("REVIEW"),null,valid()); assertEquals(NO_COMMAND,r.code()); assertFalse(r.canSynchronize()); }
    @Test void mismatchIsFinancial() { assertEquals(PAYMENT_MISMATCH,OrderIncidentClassifier.classify(order("REVIEW"),null,List.of(payment(expiry.minusSeconds(1),BigDecimal.ONE))).code()); }
    @Test void multipleSuccessfulPaymentsRequireReview() { assertEquals(PAYMENT_UNVERIFIED,OrderIncidentClassifier.classify(order("REVIEW"),null,List.of(valid().get(0),valid().get(0))).code()); }
    @Test void cancelledDoesNotProveNoDispense() { var r=OrderIncidentClassifier.classify(order("REVIEW"),command("CANCELLED",null,null,List.of(),false),valid()); assertEquals(COMMAND_CANCELLED,r.code()); assertFalse(r.canSynchronize()); }
    @Test void uncertainDoesNotAuthorizeSynchronization() { var r=OrderIncidentClassifier.classify(order("REVIEW"),command("UNCERTAIN",null,null,List.of(),false),valid()); assertEquals(DEVICE_RESULT_UNKNOWN,r.code()); assertFalse(r.canSynchronize()); }
    @Test void matchingSuccessProvidesExecutionCandidate() { var r=OrderIncidentClassifier.classify(order("REVIEW"),command("SUCCESS","SUCCESS",volume,List.of(),false),valid()); assertEquals(VERIFIED_SUCCESS,r.code()); assertTrue(r.canSynchronize()); assertEquals(10L,r.executionId()); }
    @Test void zeroVolumeFailureRequiresPaymentHandling() { var r=OrderIncidentClassifier.classify(order("REVIEW"),command("FAILED","FAILED",BigDecimal.ZERO,List.of(),false),valid()); assertEquals(VERIFIED_FAILURE,r.code()); assertFalse(r.canSynchronize()); }
    @Test void partialVolumeBlocked() { assertEquals(EVIDENCE_INCONSISTENT,OrderIncidentClassifier.classify(order("REVIEW"),command("SUCCESS","SUCCESS",new BigDecimal("0.05"),List.of(),false),valid()).code()); }
    @Test void conflictingEvidenceBlocked() { assertEquals(EVIDENCE_INCONSISTENT,OrderIncidentClassifier.classify(order("REVIEW"),command("SUCCESS","SUCCESS",volume,List.of(new DeviceEvidence(11L,"FAILED",BigDecimal.ZERO,expiry)),false),valid()).code()); }
    @Test void truncatedEvidenceBlocked() { assertFalse(OrderIncidentClassifier.classify(order("REVIEW"),command("SUCCESS","SUCCESS",volume,List.of(),true),valid()).canSynchronize()); }
}
