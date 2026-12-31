package com.hotel.policy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class StandardRefundPolicy implements RefundPolicy {

    @Override
    public RefundResult calculateRefund(BigDecimal totalPrice, LocalDate checkInDate, LocalDate cancellationDate) {
        if (cancellationDate == null) cancellationDate = LocalDate.now();
        if (totalPrice == null) totalPrice = BigDecimal.ZERO;

        long daysBeforeCheckIn = ChronoUnit.DAYS.between(cancellationDate, checkInDate);

        double refundRatio;
        String desc;

        if (daysBeforeCheckIn > 14) {
            refundRatio = 1.0; // 100%
            desc = "Annulation à plus de 14 jours : Remboursement intégral (100%)";
        } else if (daysBeforeCheckIn >= 7) {
            refundRatio = 0.70; // 70%
            desc = "Annulation entre 7 et 14 jours : Remboursement à 70% (Pénalité de 30%)";
        } else if (daysBeforeCheckIn >= 2) { // 48 heures = 2 jours
            refundRatio = 0.50; // 50%
            desc = "Annulation entre 48h et 7 jours : Remboursement à 50% (Pénalité de 50%)";
        } else {
            refundRatio = 0.0; // 0%
            desc = "Annulation à moins de 48 heures : Aucun remboursement (Pénalité de 100%)";
        }

        BigDecimal refundAmount = totalPrice.multiply(BigDecimal.valueOf(refundRatio)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal penaltyAmount = totalPrice.subtract(refundAmount).setScale(2, RoundingMode.HALF_UP);

        return new RefundResult(refundAmount, penaltyAmount, refundRatio * 100, desc);
    }
}
