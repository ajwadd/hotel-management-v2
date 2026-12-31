package com.hotel.policy;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface RefundPolicy {

    class RefundResult {
        private final BigDecimal refundAmount;
        private final BigDecimal penaltyAmount;
        private final double refundPercentage;
        private final String policyDescription;

        public RefundResult(BigDecimal refundAmount, BigDecimal penaltyAmount, double refundPercentage, String policyDescription) {
            this.refundAmount = refundAmount;
            this.penaltyAmount = penaltyAmount;
            this.refundPercentage = refundPercentage;
            this.policyDescription = policyDescription;
        }

        public BigDecimal getRefundAmount() { return refundAmount; }
        public BigDecimal getPenaltyAmount() { return penaltyAmount; }
        public double getRefundPercentage() { return refundPercentage; }
        public String getPolicyDescription() { return policyDescription; }
    }

    RefundResult calculateRefund(BigDecimal totalPrice, LocalDate checkInDate, LocalDate cancellationDate);
}
